#include <jni.h>
#include <opencv2/opencv.hpp>
#include <cstring>
#include <algorithm>

extern "C"
JNIEXPORT jint JNICALL
Java_com_example_edgeviewer_MainActivity_testOpenCV(JNIEnv* env, jobject /* this */) {
    cv::Mat m = cv::Mat::eye(3, 3, CV_8UC1);
    return m.rows;  // Should return 3
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_edgeviewer_MainActivity_nativeHello(JNIEnv* env, jobject /* this */) {
    return env->NewStringUTF("EdgeViewer JNI ready");
}

extern "C"
JNIEXPORT void JNICALL
Java_com_example_edgeviewer_MainActivity_processFrame(JNIEnv* env, jobject /* this */,
                                                    jbyteArray inputArray, jint width, jint height,
                                                    jbyteArray outputArray) {
    jsize inLen = env->GetArrayLength(inputArray);
    jsize outLen = env->GetArrayLength(outputArray);

    jbyte* inBuf = env->GetByteArrayElements(inputArray, nullptr);
    jbyte* outBuf = env->GetByteArrayElements(outputArray, nullptr);

    jsize copyLen = std::min(inLen, outLen);
    if (copyLen > 0) {
        std::memcpy(outBuf, inBuf, copyLen);
    }
    if (outLen > copyLen) {
        std::memset(outBuf + copyLen, 0, outLen - copyLen);
    }

    env->ReleaseByteArrayElements(outputArray, outBuf, 0);
    env->ReleaseByteArrayElements(inputArray, inBuf, JNI_ABORT);
}
