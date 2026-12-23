package dev.aaip2lite;
import org.json.*;import org.junit.Test;import org.junit.Assume;
import static org.junit.Assert.*;
public class SearchClientTest {
 @Test public void realSchemaAndPartialFailures() throws Exception {
  JSONObject response=new JSONObject("{\"partial\":true,\"engine_errors\":[{\"error\":\"timeout\"}],\"results\":[{\"title\":\"Android\",\"url\":\"https://developer.android.com/\",\"snippets\":[\"official documentation\",\"second excerpt\"]}]}");
  String text=SearchClient.parse(response);assertTrue(text.contains("official documentation"));assertTrue(text.contains("second excerpt"));assertTrue(text.contains("https://developer.android.com/"));
 }
 @Test public void unsafeResultUrlsIgnored() throws Exception {assertEquals("",SearchClient.parse(new JSONObject("{\"results\":[{\"url\":\"javascript:alert(1)\"}]}")));}
 @Test public void missingResultsRejected() throws Exception {try{SearchClient.parse(new JSONObject("{}"));fail();}catch(java.io.IOException expected){}}
 @Test public void liveEdgeThroughActualJavaClient() throws Exception {
  Assume.assumeTrue("1".equals(System.getenv("AAIP2LITE_LIVE_SEARCH")));
  String result=SearchClient.edge("https://edgesearch-test-23568913.qwen-rag.workers.dev/","Android official documentation");
  assertTrue(result.contains("https://"));assertTrue(result.contains("[1]"));System.out.println("LIVE_EDGESearch_JAVA_CLIENT_PASS\n"+result);
 }
}
