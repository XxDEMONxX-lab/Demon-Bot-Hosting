#include <jni.h>
#include <node.h>
#include <string>
#include <vector>
extern "C" JNIEXPORT jint JNICALL
Java_com_demonbothosting_mobile_NodeBridge_startNodeWithArguments(JNIEnv* env,jclass,jobjectArray arguments) {
 if(arguments==nullptr)return 2;
 const jsize count=env->GetArrayLength(arguments);
 if(count<=0)return 2;
 std::vector<std::string> values; values.reserve(static_cast<size_t>(count));
 for(jsize i=0;i<count;++i){
  auto value=static_cast<jstring>(env->GetObjectArrayElement(arguments,i));
  if(value==nullptr)return 2;
  const char* chars=env->GetStringUTFChars(value,nullptr);
  if(chars==nullptr){env->DeleteLocalRef(value);return 3;}
  values.emplace_back(chars);env->ReleaseStringUTFChars(value,chars);env->DeleteLocalRef(value);
 }
 std::vector<char*> argv;argv.reserve(values.size()+1);
 for(auto& value:values)argv.push_back(value.data());
 argv.push_back(nullptr);
 return static_cast<jint>(node::Start(static_cast<int>(count),argv.data()));
}