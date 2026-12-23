#include <jni.h>
#include <llama.h>
#include <atomic>
#include <string>
#include <vector>
#include <algorithm>
#include <chrono>
#include <mutex>
#include <sstream>
#include <memory>

static llama_model *model=nullptr;
static llama_context *ctx=nullptr;
static llama_adapter_lora *critic=nullptr;
static std::atomic<bool> cancelled(false);
static std::atomic<int64_t> deadline_ms(0),started_ms(0);
static std::atomic<int> prompt_done(0),prompt_total(0),generated(0);
static std::mutex snapshot_lock,log_lock;
static std::string partial_output,result_note,last_log;
static bool reviewing=false;
static bool cached_review=false;
static int cached_prompt_tokens=0;
static std::vector<llama_token> decoded_tokens;
static std::atomic<int> reused_tokens(0),prefill_ms(0),generation_ms(0),gen_threads(2),batch_threads(4);
static void invalidate_cache(){cached_prompt_tokens=0;decoded_tokens.clear();if(ctx)llama_memory_clear(llama_get_memory(ctx),false);}
static int64_t now_ms(){return std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now().time_since_epoch()).count();}
static bool expired(){auto d=deadline_ms.load();return d>0&&now_ms()>=d;}
static bool aborting(void*){return cancelled.load()||expired();}
static void fail(JNIEnv *e,const std::string &msg){e->ThrowNew(e->FindClass("java/lang/IllegalStateException"),msg.c_str());}
static std::string text(JNIEnv *e,jstring s){const char *c=e->GetStringUTFChars(s,nullptr);std::string r(c);e->ReleaseStringUTFChars(s,c);return r;}
static std::string bytes(JNIEnv *e,jbyteArray b){std::string s(e->GetArrayLength(b),' ');e->GetByteArrayRegion(b,0,s.size(),reinterpret_cast<jbyte*>(s.data()));return s;}
static jbyteArray array(JNIEnv *e,const std::string &s){auto a=e->NewByteArray(s.size());e->SetByteArrayRegion(a,0,s.size(),reinterpret_cast<const jbyte*>(s.data()));return a;}
static std::string meta(const char *key){char b[512]={};if(model)llama_model_meta_val_str(model,key,b,sizeof(b));return b;}
static void capture_log(enum ggml_log_level level,const char *message,void*){if(level>=GGML_LOG_LEVEL_ERROR){std::lock_guard<std::mutex> l(log_lock);last_log=std::string(message).substr(0,1200);}}
static std::string diagnostic(const std::string &stage,int code){
 std::ostringstream s;s<<(reviewing?"critic":"core")<<" stage="<<stage<<" code="<<code<<" reason="<<(cancelled?"user_stop":expired()?"deadline":"backend_error")<<" input="<<prompt_done<<"/"<<prompt_total<<" output="<<generated<<" elapsed_ms="<<(now_ms()-started_ms);
 std::lock_guard<std::mutex> l(log_lock);if(!last_log.empty())s<<" backend="<<last_log;return s.str();
}
static void snapshot(const std::string &s){std::lock_guard<std::mutex> l(snapshot_lock);partial_output=s;}
static void note(const std::string &s){std::lock_guard<std::mutex> l(snapshot_lock);result_note=s;}
static void release(){cached_prompt_tokens=0;decoded_tokens.clear();if(ctx)llama_free(ctx);ctx=nullptr;if(critic)llama_adapter_lora_free(critic);critic=nullptr;if(model)llama_model_free(model);model=nullptr;}
extern "C" JNIEXPORT jintArray JNICALL Java_dev_aaip2lite_NativeEngine_progress(JNIEnv *e,jclass){jint v[]={prompt_done.load(),prompt_total.load(),generated.load(),reused_tokens.load(),prefill_ms.load(),generation_ms.load()};auto a=e->NewIntArray(6);e->SetIntArrayRegion(a,0,6,v);return a;}
extern "C" JNIEXPORT jbyteArray JNICALL Java_dev_aaip2lite_NativeEngine_partial(JNIEnv *e,jclass){std::lock_guard<std::mutex> l(snapshot_lock);return array(e,partial_output);}
extern "C" JNIEXPORT jbyteArray JNICALL Java_dev_aaip2lite_NativeEngine_statusNote(JNIEnv *e,jclass){std::lock_guard<std::mutex> l(snapshot_lock);return array(e,result_note);}
extern "C" JNIEXPORT jbyteArray JNICALL Java_dev_aaip2lite_NativeEngine_details(JNIEnv *e,jclass){return array(e,"native_build=Release; CPU only; arch="+meta("general.architecture")+"; model="+meta("general.name")+"; template="+(model&&llama_model_chat_template(model,nullptr)?"GGUF":"missing")+"; context="+std::to_string(ctx?llama_n_ctx(ctx):0)+"; threads="+std::to_string(gen_threads)+"/"+std::to_string(batch_threads)+"; critic="+(critic?"loaded":"not_loaded"));}
extern "C" JNIEXPORT jint JNICALL Java_dev_aaip2lite_NativeEngine_count(JNIEnv *e,jclass,jbyteArray input){if(!model){fail(e,"Model not loaded");return 0;}auto s=bytes(e,input);return -llama_tokenize(llama_model_get_vocab(model),s.data(),s.size(),nullptr,0,true,true);}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_setThreads(JNIEnv*,jclass,jint gen,jint batch){invalidate_cache();gen_threads=std::clamp((int)gen,1,8);batch_threads=std::clamp((int)batch,1,8);if(ctx)llama_set_n_threads(ctx,gen_threads,batch_threads);}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_resetSession(JNIEnv*,jclass){invalidate_cache();reused_tokens=0;}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_stop(JNIEnv*,jclass){cancelled=true;}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_close(JNIEnv*,jclass){release();}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_load(JNIEnv *e,jclass,jstring core,jstring adapter,jint context,jint threads){
 release();cancelled=false;deadline_ms=0;llama_log_set(capture_log,nullptr);llama_backend_init();
 auto mp=llama_model_default_params();mp.n_gpu_layers=0;mp.load_mode=LLAMA_LOAD_MODE_MMAP;
 model=llama_model_load_from_file(text(e,core).c_str(),mp);
 if(!model){fail(e,"GGUF core load failed; verify model format and available RAM");return;}
 auto cp=llama_context_default_params();cp.n_ctx=std::clamp((int)context,1024,8192);cp.n_batch=128;cp.n_ubatch=64;cp.n_threads=std::clamp((int)threads,1,8);cp.n_threads_batch=cp.n_threads;gen_threads=cp.n_threads;batch_threads=cp.n_threads_batch;cp.abort_callback=aborting;
 ctx=llama_init_from_model(model,cp);
 if(!ctx){release();fail(e,"Context allocation failed; use smaller context");return;}
 std::string path=text(e,adapter);
 if(!path.empty()){critic=llama_adapter_lora_init(model,path.c_str());if(!critic){release();fail(e,"Critic adapter load failed; verify matching core");}}
 snapshot("");note("");
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_dev_aaip2lite_NativeEngine_format(JNIEnv *e,jclass,jbyteArray sys,jbyteArray usr){
 if(!model){fail(e,"Model not loaded");return nullptr;}
 auto system=bytes(e,sys),user=bytes(e,usr);const char *tmpl=llama_model_chat_template(model,nullptr);
 if(!tmpl){fail(e,"GGUF has no chat template; choose a supported instruction model");return nullptr;}
 llama_chat_message messages[]={{"system",system.c_str()},{"user",user.c_str()}};
 int n=llama_chat_apply_template(tmpl,messages,2,true,nullptr,0);
 if(n<0){fail(e,"Unsupported GGUF chat template; no forced ChatML substitution was applied");return nullptr;}
 std::vector<char> out(n+1);int actual=llama_chat_apply_template(tmpl,messages,2,true,out.data(),out.size());
 if(actual<0){fail(e,"Chat template formatting failed");return nullptr;}
 std::string prompt(out.data(),actual);
 // Qwen3 non-thinking prefix only for Qwen3, not every model family.
 if(meta("general.architecture")=="qwen3")prompt+="<think>\n\n</think>\n\n";
 return array(e,prompt);
}
static int decode(llama_batch_ext *batch,const llama_token *tokens,int size,int start){
 llama_batch_ext_clear(batch);
 for(int j=0;j<size;j++){int idx=llama_batch_ext_add_token(batch,0,tokens[j]);llama_pos pos=start+j;if(idx<0||!llama_batch_ext_set_pos(batch,idx,&pos))return -10;}
 if(!llama_batch_ext_set_output_logits(batch,size-1,true))return -11;
 return llama_process(ctx,LLAMA_PROCESS_TYPE_DECODE,batch);
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_dev_aaip2lite_NativeEngine_generate(JNIEnv *e,jclass,jbyteArray input,jint limit,jboolean review,jint seconds){
 if(!ctx){fail(e,"Model not loaded");return nullptr;}
 reviewing=review;cancelled=false;started_ms=now_ms();deadline_ms=started_ms+1000LL*std::clamp((int)seconds,1,180);prompt_done=0;prompt_total=0;generated=0;reused_tokens=0;prefill_ms=0;generation_ms=0;snapshot("");note("");{std::lock_guard<std::mutex> l(log_lock);last_log.clear();}
 if(review&&!critic){fail(e,"Critic not loaded");return nullptr;}
 float scale=1.f;auto a=critic;
 int ret=llama_set_adapters_lora(ctx,review?&a:nullptr,review?1:0,review?&scale:nullptr);
 if(ret!=0){invalidate_cache();fail(e,diagnostic("adapter_switch",ret));return nullptr;}
 if(cached_review!=(bool)review)invalidate_cache();cached_review=review;
 auto prompt=bytes(e,input);const auto *vocab=llama_model_get_vocab(model);
 int count=-llama_tokenize(vocab,prompt.data(),prompt.size(),nullptr,0,true,true);
 if(count<=0){fail(e,"Prompt tokenization failed");return nullptr;}
 int cap=std::clamp((int)limit,1,512);prompt_total=count;
 if(count+cap+4>(int)llama_n_ctx(ctx)){fail(e,"Context budget exceeded: input="+std::to_string(count)+"; use shorter history");return nullptr;}
 std::vector<llama_token> tokens(count);ret=llama_tokenize(vocab,prompt.data(),prompt.size(),tokens.data(),count,true,true);
 if(ret!=count){fail(e,"Inconsistent prompt tokenization");return nullptr;}
 std::unique_ptr<llama_batch_ext,decltype(&llama_batch_ext_free)> batch(llama_batch_ext_init(ctx),llama_batch_ext_free);
 if(!batch){fail(e,"Cannot allocate decode batch");return nullptr;}
 // Reuse only identical token prefixes under the same adapter. Re-decode the final
 // prompt token even on an exact match so that output logits cannot be stale.
 int common=0;while(meta("general.architecture")=="qwen3"&&common<std::min(cached_prompt_tokens,count-1)&&decoded_tokens[common]==tokens[common])common++;
 // Match the original prefill chunk boundaries; changing batch shapes can
 // alter floating-point logits and destabilize greedy output.
 common=(common/64)*64;
 if(common==0)invalidate_cache();
 else if(!llama_memory_seq_rm(llama_get_memory(ctx),0,common,-1)){invalidate_cache();common=0;}
 decoded_tokens.resize(common);reused_tokens=common;prompt_done=common;
 auto prefill_start=now_ms();
 for(int i=common;i<count;i+=64){int size=std::min(64,count-i);
  if(aborting(nullptr)){auto error=diagnostic("prompt",2);invalidate_cache();fail(e,error);return nullptr;}
  ret=decode(batch.get(),tokens.data()+i,size,i);if(ret!=0){auto error=diagnostic("prompt",ret);invalidate_cache();fail(e,error);return nullptr;}
  decoded_tokens.insert(decoded_tokens.end(),tokens.begin()+i,tokens.begin()+i+size);prompt_done=i+size;
 }
 cached_prompt_tokens=count;prefill_ms=now_ms()-prefill_start;auto generation_start=now_ms();
 std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sampler(llama_sampler_chain_init(llama_sampler_chain_default_params()),llama_sampler_free);
 llama_sampler_chain_add(sampler.get(),llama_sampler_init_greedy());
 std::string output;bool ended=false;ret=0;
 for(int i=0;i<cap;i++){
  if(aborting(nullptr)){note(diagnostic("generation",2));break;}
  auto t=llama_sampler_sample(sampler.get(),ctx,-1);if(llama_vocab_is_eog(vocab,t)){ended=true;break;}
  char buf[256];int len=llama_token_to_piece(vocab,t,buf,sizeof(buf),0,false);
  if(len<0){std::vector<char>b(-len);len=llama_token_to_piece(vocab,t,b.data(),b.size(),0,false);if(len>0)output.append(b.data(),len);}else if(len>0)output.append(buf,len);
  generated=i+1;snapshot(output);
  if(i+1==cap){note("Token limit reached; output may be incomplete");break;}
  if(aborting(nullptr)){note(diagnostic("generation",2));break;}
  ret=decode(batch.get(),&t,1,count+i);if(ret!=0){note(diagnostic("generation",ret));break;}decoded_tokens.push_back(t);
 }
 generation_ms=now_ms()-generation_start;
 if(aborting(nullptr)||ret!=0)invalidate_cache();
 if(ended)note("");
 if(output.empty()&&(aborting(nullptr)||ret!=0)){fail(e,diagnostic("generation",ret));return nullptr;}
 // Never throw away already generated bytes just because the next decode timed out.
 return array(e,output);
}
