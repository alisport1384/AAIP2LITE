#include <jni.h>
#include <llama.h>
#include <atomic>
#include <string>
#include <vector>
#include <algorithm>
#include <chrono>

static llama_model *model=nullptr;
static llama_context *ctx=nullptr;
static llama_adapter_lora *critic=nullptr;
static std::atomic<bool> cancelled(false);
static std::atomic<int64_t> deadline_ms(0);
static std::atomic<int> prompt_done(0),prompt_total(0),generated(0);
static int64_t now_ms(){return std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now().time_since_epoch()).count();}
static bool expired(){auto d=deadline_ms.load();return d>0&&now_ms()>=d;}
static bool aborting(void*) { return cancelled.load()||expired(); }
static const char *stop_reason(){return expired()?"Generation deadline exceeded; no critic verdict is available":"Generation stopped or decode failed";}
extern "C" JNIEXPORT jintArray JNICALL Java_dev_aaip2lite_NativeEngine_progress(JNIEnv *e,jclass){jint values[]={prompt_done.load(),prompt_total.load(),generated.load()};auto a=e->NewIntArray(3);e->SetIntArrayRegion(a,0,3,values);return a;}
static void fail(JNIEnv *e,const char *msg){e->ThrowNew(e->FindClass("java/lang/IllegalStateException"),msg);}
static std::string text(JNIEnv *e,jstring s){const char *c=e->GetStringUTFChars(s,nullptr);std::string r(c);e->ReleaseStringUTFChars(s,c);return r;}
static void release(){if(ctx)llama_free(ctx);ctx=nullptr;if(critic)llama_adapter_lora_free(critic);critic=nullptr;if(model)llama_model_free(model);model=nullptr;}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_stop(JNIEnv*,jclass){cancelled=true;}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_close(JNIEnv*,jclass){release();}
extern "C" JNIEXPORT void JNICALL Java_dev_aaip2lite_NativeEngine_load(JNIEnv *e,jclass,jstring core,jstring adapter,jint context,jint threads){
 release();cancelled=false;llama_backend_init();
 auto mp=llama_model_default_params();mp.n_gpu_layers=0;mp.load_mode=LLAMA_LOAD_MODE_MMAP;
 model=llama_model_load_from_file(text(e,core).c_str(),mp);
 if(!model){fail(e,"GGUF core load failed");return;}
 auto cp=llama_context_default_params();cp.n_ctx=std::clamp((int)context,1024,8192);cp.n_batch=128;cp.n_ubatch=64;cp.n_threads=std::clamp((int)threads,1,4);cp.n_threads_batch=cp.n_threads;cp.abort_callback=aborting;
 ctx=llama_init_from_model(model,cp);
 if(!ctx){release();fail(e,"Context allocation failed; try a smaller context");return;}
 std::string path=text(e,adapter);
 if(!path.empty()){critic=llama_adapter_lora_init(model,path.c_str());if(!critic){release();fail(e,"Critic adapter load failed; verify matching core");}}
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_dev_aaip2lite_NativeEngine_generate(JNIEnv *e,jclass,jbyteArray input,jint limit,jboolean review,jint timeoutSeconds){
 if(!ctx){fail(e,"Model not loaded");return nullptr;}
 cancelled=false;deadline_ms=now_ms()+1000LL*std::clamp((int)timeoutSeconds,1,180);prompt_done=0;prompt_total=0;generated=0;
 if(review&&!critic){fail(e,"Critic not loaded");return nullptr;}
 float scale=1.f;auto a=critic;
 if(llama_set_adapters_lora(ctx,review?&a:nullptr,review?1:0,review?&scale:nullptr)!=0){fail(e,"Adapter switch failed");return nullptr;}
 llama_memory_clear(llama_get_memory(ctx),true);
 const auto n=e->GetArrayLength(input);std::string prompt(n,' ');e->GetByteArrayRegion(input,0,n,reinterpret_cast<jbyte*>(prompt.data()));
 const auto *vocab=llama_model_get_vocab(model);
 int count=-llama_tokenize(vocab,prompt.data(),prompt.size(),nullptr,0,false,true);
 if(count<=0){fail(e,"Prompt tokenization failed");return nullptr;}
 int cap=std::clamp((int)limit,8,512);prompt_total=count;
 if(count+cap+4>(int)llama_n_ctx(ctx)){fail(e,"Context budget exceeded; shorten evidence/history or increase context in settings");return nullptr;}
 std::vector<llama_token> tokens(count);llama_tokenize(vocab,prompt.data(),prompt.size(),tokens.data(),count,false,true);
 for(int i=0;i<count;i+=128){int size=std::min(128,count-i);if(aborting(nullptr)||llama_decode(ctx,llama_batch_get_one(tokens.data()+i,size))!=0){fail(e,stop_reason());return nullptr;}prompt_done=i+size;}
 auto *sampler=llama_sampler_chain_init(llama_sampler_chain_default_params());
 llama_sampler_chain_add(sampler,llama_sampler_init_top_k(20));
 llama_sampler_chain_add(sampler,llama_sampler_init_top_p(.8f,1));
 llama_sampler_chain_add(sampler,llama_sampler_init_temp(.7f));
 llama_sampler_chain_add(sampler,llama_sampler_init_dist(42));
 std::string output;
 for(int i=0;i<cap&&!aborting(nullptr);i++){
  llama_token t=llama_sampler_sample(sampler,ctx,-1);if(llama_vocab_is_eog(vocab,t))break;
  char buf[256];int len=llama_token_to_piece(vocab,t,buf,sizeof(buf),0,false);
  if(len<0){std::vector<char>b(-len);len=llama_token_to_piece(vocab,t,b.data(),b.size(),0,false);if(len>0)output.append(b.data(),len);}else if(len>0)output.append(buf,len);
  generated=i+1;
  if(aborting(nullptr)||llama_decode(ctx,llama_batch_get_one(&t,1))!=0){llama_sampler_free(sampler);fail(e,stop_reason());return nullptr;}
 }
 llama_sampler_free(sampler);
 if(aborting(nullptr)){fail(e,stop_reason());return nullptr;}
 jbyteArray out=e->NewByteArray(output.size());e->SetByteArrayRegion(out,0,output.size(),reinterpret_cast<const jbyte*>(output.data()));return out;
}
