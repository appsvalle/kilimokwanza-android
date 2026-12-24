/* SPDX-License-Identifier: Apache-2.0 */
package org.kilimokwanza.news;
import android.app.Instrumentation;
import android.os.Bundle;
import org.json.JSONObject;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Exercises the existing reader's real helpers without launching an activity or network call. */
public final class ReaderInstrumentation extends Instrumentation {
 private int passed;
 private void check(boolean ok,String name){if(!ok)throw new AssertionError(name);passed++;}
 private Object invoke(String name,Class<?> type,Object arg)throws Exception{
  Method m=MainActivity.class.getDeclaredMethod(name,type);m.setAccessible(true);return m.invoke(null,arg);
 }
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){Bundle result=new Bundle();try{
  check(invoke("plain",String.class,"<p>Fictional <b>harvest</b> &amp; learning</p>").equals("Fictional harvest & learning"),"HTML and entities become readable text");
  check(invoke("plain",String.class,"<p>Habari — kilimo</p>").equals("Habari — kilimo"),"Unicode text preserved");
  check(invoke("plain",String.class,"").equals(""),"Empty text handled");
  Method rendered=MainActivity.class.getDeclaredMethod("rendered",JSONObject.class,String.class);rendered.setAccessible(true);
  check(rendered.invoke(null,new JSONObject().put("title",new JSONObject().put("rendered","Invented crop story")),"title").equals("Invented crop story"),"Rendered title extracted");
  check(rendered.invoke(null,new JSONObject(),"content").equals(""),"Missing content handled");
  check(rendered.invoke(null,new JSONObject().put("content",new JSONObject()),"content").equals(""),"Missing rendered field handled");
  check(invoke("date",JSONObject.class,new JSONObject().put("date","2025-06-02T11:30:00")).equals("2 Jun 2025"),"Original article date preserved");
  check(invoke("date",JSONObject.class,new JSONObject().put("date","not-a-date")).equals(""),"Malformed date safe");
  check(invoke("date",JSONObject.class,new JSONObject()).equals(""),"Absent date safe");
  byte[] sample="Fictional pagination error — mfano".getBytes(StandardCharsets.UTF_8);
  check(Arrays.equals((byte[])invoke("readError",InputStream.class,new ByteArrayInputStream(sample)),sample),"UTF-8 error response preserved");
  check(((byte[])invoke("readError",InputStream.class,new ByteArrayInputStream(new byte[20000]))).length<=8192,"Error response memory bounded");
  check(((byte[])invoke("readError",InputStream.class,new ByteArrayInputStream(new byte[0]))).length==0,"Empty error response handled");
  result.putString("result",passed+" Android reader checks passed; fictional inputs; no live requests");finish(0,result);
 }catch(Throwable e){result.putString("error",e.toString());finish(1,result);}}
}
