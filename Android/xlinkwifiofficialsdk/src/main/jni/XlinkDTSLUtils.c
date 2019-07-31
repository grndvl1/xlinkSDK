//
// Created by tdh－pc on 17/2/16.
//
#include "XlinkDTSLUtils.h"
#include <stdlib.h>
#include <stdio.h>
#include <android/log.h>
#include "tinydtls/dtls.h"
#include "tinydtls/tinydtls.h"
#include "tinydtls/dtls_config.h"
#include "tinydtls/dtls_time.h"
#include "tinydtls/sha2.h"
#include "tinydtls/session.h"
#include "tinydtls/session.h"
# include <unistd.h>
#include <pthread.h>

static jstring stoJstring(JNIEnv *env, const char *pat);

#define Xlink_DEBUG_NDK(...)  __android_log_print(ANDROID_LOG_WARN, "NDK",__VA_ARGS__);

//tinyDTLS
static dtls_context_t *dtls_context;
session_t dst;
struct sockaddr_in toAddr;
struct sockaddr_in recaddr;
int sockfd;

static const unsigned char ecdsa_priv_key[] = {
        0x41, 0xC1, 0xCB, 0x6B, 0x51, 0x24, 0x7A, 0x14,
        0x43, 0x21, 0x43, 0x5B, 0x7A, 0x80, 0xE7, 0x14,
        0x89, 0x6A, 0x33, 0xBB, 0xAD, 0x72, 0x94, 0xCA,
        0x40, 0x14, 0x55, 0xA1, 0x94, 0xA9, 0x49, 0xFA};

static const unsigned char ecdsa_pub_key_x[] = {
        0x36, 0xDF, 0xE2, 0xC6, 0xF9, 0xF2, 0xED, 0x29,
        0xDA, 0x0A, 0x9A, 0x8F, 0x62, 0x68, 0x4E, 0x91,
        0x63, 0x75, 0xBA, 0x10, 0x30, 0x0C, 0x28, 0xC5,
        0xE4, 0x7C, 0xFB, 0xF2, 0x5F, 0xA5, 0x8F, 0x52};

static const unsigned char ecdsa_pub_key_y[] = {
        0x71, 0xA0, 0xD4, 0xFC, 0xDE, 0x1A, 0xB8, 0x78,
        0x5A, 0x3C, 0x78, 0x69, 0x35, 0xA7, 0xCF, 0xAB,
        0xE9, 0x3F, 0x98, 0x72, 0x09, 0xDA, 0xED, 0x0B,
        0x4F, 0xAB, 0xC3, 0x6F, 0xC7, 0x72, 0xF8, 0x29};


static int
read_from_peer(struct dtls_context_t *ctx,
               session_t *session, uint8 *data, size_t len) {
    Xlink_DEBUG_NDK("read_from_peer buflen=%d,data=", len);
    //解密完的结果回调到java层去处理
    struct sockaddr_in addr;
    struct sockaddr_in *p;
    p = (struct sockaddr_in *) &session->addr.sa;
    addr = *p;
    char *addrproce = NULL;
    char port[6];
    memset(port, 0, 6);
    addrproce = inet_ntoa(addr.sin_addr);
    sprintf(port, "%d", htons(addr.sin_port));

    onReceiveDecryptData(len, data, addrproce, port);
    return len;
}

static int
send_to_peer(struct dtls_context_t *ctx,
             session_t *session, uint8 *data, size_t len) {
    Xlink_DEBUG_NDK("send_to_peer-----------------------------------");
    Xlink_DEBUG_NDK("send_to_peer buflen=%d,data=", len);

    struct sockaddr_in addr;
    struct sockaddr_in *p;
    p = (struct sockaddr_in *) &session->addr.sin;
    addr = *p;
    char *addrproce = NULL;
    char port[6];
    memset(port, 0, 6);
    addrproce = inet_ntoa(addr.sin_addr);
    sprintf(port, "%d", htons(addr.sin_port));

    onReceiveEncryptData(len, data, addrproce, port);
    return len;
}

int tinyDTLS_event(struct dtls_context_t *ctx, session_t *session,
                   dtls_alert_level_t level, unsigned short code) {
    unsigned char buf[2];
    buf[0] = code >> 8;
    buf[1] = code & 0xff;

    struct sockaddr_in addr;
    struct sockaddr_in *p;
    p = (struct sockaddr_in *) &session->addr.sin;
    addr = *p;
    char *addrproce = NULL;
    addrproce = inet_ntoa(addr.sin_addr);
    onEventNotify((int) level, 2, buf, addrproce);

    dtls_peer_t *peer = dtls_get_peer(ctx, session);
    /*  if((code == DTLS_EVENT_CONNECTED)&&(tempbuf != NULL))
      {
          Xlink_DEBUG_NDK("tempbuf=%s,tempbuf len=%d", tempbuf,strlen(tempbuf));
          dtls_send(ctx, peer, DTLS_CT_APPLICATION_DATA, tempbuf, strlen(tempbuf));
          memset(tempbuf,0,strlen(tempbuf));
      }*/
    Xlink_DEBUG_NDK("tinyDTLS_event code = %d\n", code);

    if (DTLS_EVENT_CONNECTED == code) {
        Xlink_DEBUG_NDK("DTLS_EVENT_CONNECTED");
    }

    if((level==2) && (code==0x10)) {
        if (peer) {
            dtls_free_peer(peer);
        }
    }
    return code;

}

#ifdef DTLS_PSK

/* This function is the "key store" for tinyDTLS. It is called to
 * retrieve a key for the given identity within this particular
 * session. */
static int
get_psk_info(struct dtls_context_t *ctx, const session_t *session,
             dtls_credentials_type_t type,
             const unsigned char *id, size_t id_len,
             unsigned char *result, size_t result_length) {
    Xlink_DEBUG_NDK("get_psk_info()");
    struct keymap_t {
        unsigned char *id;
        size_t id_length;
        unsigned char *key;
        size_t key_length;
    } psk[3] = {
            {(unsigned char *) "Xlink_Identify",  14,
                    (unsigned char *) "secretPSK",    9},
            {(unsigned char *) "default identity", 16,
                    (unsigned char *) "\x11\x22\x33", 3},
            {(unsigned char *) "\0",               2,
                    (unsigned char *) "",             1}
    };

    //printf("result =%d  %s  %d\n",id,id_len);

    if ((type == DTLS_PSK_HINT) || (type == DTLS_PSK_IDENTITY)) {
        int i = 0;
        memcpy(result, psk[0].id, psk[0].id_length);
        printf("result = %s  %d\n", result, psk[0].id_length);
        return psk[0].id_length;

    }

    if (type == DTLS_PSK_KEY) {
        if (id) {
            int i;
            for (i = 0; i < 3; i++) {
                printf("result =%d  %s  %d\n", i, psk[i].id, psk[i].id_length);
                if ((id_len == psk[i].id_length) && (memcmp(id, psk[i].id, id_len)) == 0) {
                    memcpy(result, psk[i].key, psk[i].key_length);
                    return psk[i].key_length;
                }
            }
        }
    }

    /* if (type != DTLS_PSK_KEY) {
         return 0;
     }

     if (id) {
         int i;
         for (i = 0; i < sizeof(psk) / sizeof(struct keymap_t); i++) {
             if (id_len == psk[i].id_length && memcmp(id, psk[i].id, id_len) == 0) {
                 if (result_length < psk[i].key_length) {
                     Xlink_DEBUG_NDK("buffer too small for PSK");
                     return dtls_alert_fatal_create(DTLS_ALERT_INTERNAL_ERROR);
                 }

                 memcpy(result, psk[i].key, psk[i].key_length);
                 return psk[i].key_length;
             }
         }
     }*/

    return dtls_alert_fatal_create(DTLS_ALERT_DECRYPT_ERROR);
}

#endif /* DTLS_PSK */

#ifdef DTLS_ECC

static int
get_ecdsa_key(struct dtls_context_t *ctx,
              const session_t *session,
              const dtls_ecdsa_key_t **result) {
    static const dtls_ecdsa_key_t ecdsa_key = {
            .curve = DTLS_ECDH_CURVE_SECP256R1,
            .priv_key = ecdsa_priv_key,
            .pub_key_x = ecdsa_pub_key_x,
            .pub_key_y = ecdsa_pub_key_y
    };

    *result = &ecdsa_key;
    return 0;
}

static int
verify_ecdsa_key(struct dtls_context_t *ctx,
                 const session_t *session,
                 const unsigned char *other_pub_x,
                 const unsigned char *other_pub_y,
                 size_t key_size) {
    return 0;
}

#endif /* DTLS_ECC */
dtls_handler_t cb = {
        .write = send_to_peer,
        .read  = read_from_peer,
        .event = tinyDTLS_event,
#ifdef DTLS_PSK
        .get_psk_info = get_psk_info,
#endif /* DTLS_PSK */
#ifdef DTLS_ECC
        .get_ecdsa_key = get_ecdsa_key,
        .verify_ecdsa_key = verify_ecdsa_key
#endif /* DTLS_ECC */
};

/**
 * 初始化
 */

static JavaVM *javaVM;
jobject _obj;

void logCallbackMethodHelper(JavaVM *vm, JNIEnv *env, const char *path, jobject *objptr) {
    jclass cls = (*env)->FindClass(env, path);
    if (cls) {
        jmethodID constr = (*env)->GetMethodID(env, cls, "OnInit", "()V");
        if (constr) {
            jobject obj = (*env)->NewObject(env, cls, constr);
            if (obj) {
                (*objptr) = (*env)->NewGlobalRef(env, obj);
            } else {
                Xlink_DEBUG_NDK("logCallbackMethodHelper: failed to create a %s object", path);
            }
        } else {
            Xlink_DEBUG_NDK("logCallbackMethodHelper: failed to get %s constructor", path);
        }
    } else {
        Xlink_DEBUG_NDK("logCallbackMethodHelper: failed to get %s class reference", path);
    }
}


JNIEXPORT void Java_io_xlink_wifi_sdk_util_XlinkDTSLUtils_initDTSL(JNIEnv *env, jobject obj,
                                                                   jbyteArray privateKey,
                                                                   jbyteArray publicKeyX,
                                                                   jbyteArray publicKeyY) {

    Xlink_DEBUG_NDK("initDTSL.");
   /* (*env)->GetJavaVM(env, &(javaVM));
    logCallbackMethodHelper(javaVM, env, "io/ge/wifi/sdk/util/XlinkDTSLUtils", &_obj);*/
    _obj=(*env)->NewGlobalRef(env,obj);
    (*env)->GetJavaVM(env,&(javaVM));

    dtls_init();
    dtls_context = dtls_new_context(sockfd);

    if (dtls_context) {
        Xlink_DEBUG_NDK("dtls_context new successful.");
        dtls_set_handler(dtls_context, &cb);
    }
}

/**
 * 清除连接peer
 */
JNIEXPORT void Java_io_xlink_wifi_sdk_util_XlinkDTSLUtils_clearPeer(JNIEnv *env, jobject obj,
                                                                    jstring jstr, jint port) {
    char *addr = NULL;
    jclass clsstring = (*env)->FindClass(env, "java/lang/String");
    jstring strencode = (*env)->NewStringUTF(env, "GB2312");
    jmethodID mid = (*env)->GetMethodID(env, clsstring, "getBytes", "(Ljava/lang/String;)[B");
    jbyteArray barr = (jbyteArray) (*env)->CallObjectMethod(env, jstr, mid,
                                                            strencode);//  String  .getBytes("GB2312");
    jsize alen2 = (*env)->GetArrayLength(env, barr);
    jbyte *ba2 = (*env)->GetByteArrayElements(env, barr, JNI_FALSE);
    if (alen2 > 0) {
        addr = (char *) malloc(alen2 + 1);   //"\0"
        memcpy(addr, ba2, alen2);
        addr[alen2] = 0;
    }
    (*env)->ReleaseByteArrayElements(env, barr, ba2, 0);  //

    memset(&toAddr, 0, sizeof(toAddr));
    toAddr.sin_family = AF_INET;
    toAddr.sin_addr.s_addr = inet_addr(addr);
    toAddr.sin_port = htons(port);

    dst.size = sizeof(dst);
    dst.addr.sin = toAddr;

    char *addrproce = NULL;
    char _port[6];
    memset(_port, 0, 6);
    addrproce = inet_ntoa(toAddr.sin_addr);
    sprintf(_port, "%d", htons(toAddr.sin_port));

//使用 rtn
    Xlink_DEBUG_NDK("dtls_destroy_peer");


        Xlink_DEBUG_NDK("-----------clearPeer----------------");

    if (dtls_context){
        dtls_free_context(dtls_context);
    }

    dtls_init();
    dtls_context = dtls_new_context(sockfd);


    if (dtls_context) {
        Xlink_DEBUG_NDK("dtls_context new successful.");
        dtls_set_handler(dtls_context, &cb);
    }
}



/**
 * 获取连接状态
 */
JNIEXPORT int Java_io_xlink_wifi_sdk_util_XlinkDTSLUtils_getState(JNIEnv *env, jobject obj,
                                                                  jstring jstr, jint port) {
    char *rtn = NULL;

    char *addr = NULL;
    jclass clsstring = (*env)->FindClass(env, "java/lang/String");
    jstring strencode = (*env)->NewStringUTF(env, "GB2312");
    jmethodID mid = (*env)->GetMethodID(env, clsstring, "getBytes", "(Ljava/lang/String;)[B");
    jbyteArray barr = (jbyteArray) (*env)->CallObjectMethod(env, jstr, mid,
                                                            strencode);//  String  .getBytes("GB2312");
    jsize alen2 = (*env)->GetArrayLength(env, barr);
    jbyte *ba2 = (*env)->GetByteArrayElements(env, barr, JNI_FALSE);
    if (alen2 > 0) {
        addr = (char *) malloc(alen2 + 1);   //"\0"
        memcpy(addr, ba2, alen2);
        addr[alen2] = 0;
    }
    (*env)->ReleaseByteArrayElements(env, barr, ba2, 0);  //

    memset(&toAddr, 0, sizeof(toAddr));
    toAddr.sin_family = AF_INET;
    toAddr.sin_addr.s_addr = inet_addr(addr);
    toAddr.sin_port = htons(port);

    dst.size = sizeof(dst);
    dst.addr.sin = toAddr;

//使用 rtn
    Xlink_DEBUG_NDK("dtls_get_peer");

    dtls_peer_t *peer = NULL;

    peer = dtls_get_peer(dtls_context, &dst);
    if (peer->state == DTLS_STATE_CONNECTED) {
        return 0;
    } else {
        return -1;
    }
}



/**
 * 加密发送数据
 */
JNIEXPORT void Java_io_xlink_wifi_sdk_util_XlinkDTSLUtils_encryptSendData(JNIEnv *env, jobject obj,
                                                                          jbyteArray data,
                                                                          jstring jstr, jint port) {
    char *rtn = NULL;
    jsize alen = (*env)->GetArrayLength(env, data);
    jbyte *ba = (*env)->GetByteArrayElements(env, data, JNI_FALSE);
    if (alen > 0) {
        rtn = (char *) malloc(alen + 1);
        memcpy(rtn, ba, alen);
        rtn[alen] = 0;
    }
    (*env)->ReleaseByteArrayElements(env, data, ba, 0);

    char *addr = NULL;
    jclass clsstring = (*env)->FindClass(env, "java/lang/String");
    jstring strencode = (*env)->NewStringUTF(env, "GB2312");
    jmethodID mid = (*env)->GetMethodID(env, clsstring, "getBytes", "(Ljava/lang/String;)[B");
    jbyteArray barr = (jbyteArray) (*env)->CallObjectMethod(env, jstr, mid,
                                                            strencode);//  String  .getBytes("GB2312");
    jsize alen2 = (*env)->GetArrayLength(env, barr);
    jbyte *ba2 = (*env)->GetByteArrayElements(env, barr, JNI_FALSE);
    if (alen2 > 0) {
        addr = (char *) malloc(alen2 + 1);   //"\0"
        memcpy(addr, ba2, alen2);
        addr[alen2] = 0;
    }
    (*env)->ReleaseByteArrayElements(env, barr, ba2, 0);  //

    memset(&toAddr, 0, sizeof(toAddr));
    toAddr.sin_family = AF_INET;
    toAddr.sin_addr.s_addr = inet_addr(addr);
    toAddr.sin_port = htons(port);

    dst.size = sizeof(dst);
    dst.addr.sin = toAddr;

    char *addrproce = NULL;
    char _port[6];
    memset(_port, 0, 6);
    addrproce = inet_ntoa(toAddr.sin_addr);
    sprintf(_port, "%d", htons(toAddr.sin_port));

//使用 rtn
    Xlink_DEBUG_NDK("dtls_write");

    if (dtls_context) {
        dtls_peer_t *peer = dtls_get_peer(dtls_context, &dst);
        if (!peer) {
            Xlink_DEBUG_NDK("没有连接,尝试连接中....");
            dtls_connect(dtls_context, &dst);
            //  dtls_write(dtls_context, &dst, rtn, alen);
            //将数据缓存到java层，直到连接成功再去进行发送
            onReceiveNoSendData(alen, rtn, addrproce, _port);
        } else {
            Xlink_DEBUG_NDK("已经连接，直接发送");
            dtls_write(dtls_context, &dst, rtn, alen);
        }
    }else{
        Xlink_DEBUG_NDK("没有连接,尝试连接中....");
        dtls_connect(dtls_context, &dst);
        //  dtls_write(dtls_context, &dst, rtn, alen);
        //将数据缓存到java层，直到连接成功再去进行发送
        onReceiveNoSendData(alen, rtn, addrproce, _port);
    }
    /* Check if peer connection already exists */

}

/**
 * 解密发送数据
 */
JNIEXPORT void Java_io_xlink_wifi_sdk_util_XlinkDTSLUtils_decryptReciveData(JNIEnv *env,
                                                                            jobject obj,
                                                                            jbyteArray data,
                                                                            jstring jstr,
                                                                            jint port) {
    char *rtn = NULL;
    jsize alen = (*env)->GetArrayLength(env, data);
    jbyte *ba = (*env)->GetByteArrayElements(env, data, JNI_FALSE);
    if (alen > 0) {
        rtn = (char *) malloc(alen + 1);
        memcpy(rtn, ba, alen);
        rtn[alen] = 0;
    }
    (*env)->ReleaseByteArrayElements(env, data, ba, 0);


    char *addr = NULL;
    jclass clsstring = (*env)->FindClass(env, "java/lang/String");
    jstring strencode = (*env)->NewStringUTF(env, "GB2312");
    jmethodID mid = (*env)->GetMethodID(env, clsstring, "getBytes", "(Ljava/lang/String;)[B");
    jbyteArray barr = (jbyteArray) (*env)->CallObjectMethod(env, jstr, mid,
                                                            strencode);//  String  .getBytes("GB2312");
    jsize alen2 = (*env)->GetArrayLength(env, barr);
    jbyte *ba2 = (*env)->GetByteArrayElements(env, barr, JNI_FALSE);
    if (alen2 > 0) {
        addr = (char *) malloc(alen2 + 1);   //"\0"
        memcpy(addr, ba2, alen2);
        addr[alen2] = 0;
    }
    (*env)->ReleaseByteArrayElements(env, barr, ba2, 0);  //

    memset(&recaddr, 0, sizeof(recaddr));
    recaddr.sin_family = AF_INET;
    recaddr.sin_addr.s_addr = inet_addr(addr);
    recaddr.sin_port = htons(port);

    dst.size = sizeof(dst);
    dst.addr.sin = recaddr;

    //使用 rtn
    Xlink_DEBUG_NDK("dtls_handle_message");
    dtls_handle_message(dtls_context, &dst, rtn, alen);
}


JNIEXPORT jstring Java_io_xlink_wifi_sdk_util_XlinkDTSLUtils_test(JNIEnv *env, jobject obj) {

    return (*env)->NewStringUTF(env, "hello jni");
}

/**
 * 没有发送成功的数据回调
 */
static jmethodID gJniMethod_noSendData = 0;

void onReceiveNoSendData(int len, unsigned char *data, char *addr, char *port) {

    Xlink_DEBUG_NDK("onReceiveNoSendData");

    if (data == NULL || addr == NULL || port == NULL) {
        Xlink_DEBUG_NDK("data or addr or port ==null");
        return;
    }

    JNIEnv *env = NULL;
    jclass cls = NULL;
    //获取env对象,绑定当前线程
    if ((*javaVM)->AttachCurrentThread(javaVM, &env, NULL) != JNI_OK) {
        return;
    }


    //获取类名
    cls = (*env)->GetObjectClass(env, _obj);
    if (cls == NULL) {
        return;
    }

    gJniMethod_noSendData = (*env)->GetMethodID(env, cls, "onReceiveNoSendData", "([B[B[B)V");

    if (NULL == gJniMethod_noSendData) {
        Xlink_DEBUG_NDK("get onReceiveNoSendData method failed");
        return;
    }
    jbyteArray jdata = (*env)->NewByteArray(env, len);
    (*env)->SetByteArrayRegion(env, jdata, 0, len, (jbyte *) data);

    int s_addr_len = strlen(addr);
    jbyteArray jaddr = (*env)->NewByteArray(env, s_addr_len);
    (*env)->SetByteArrayRegion(env, jaddr, 0, s_addr_len, (jbyte *) addr);


    int s_port_len = strlen(port);
    jbyteArray jport = (*env)->NewByteArray(env, s_port_len);
    (*env)->SetByteArrayRegion(env, jport, 0, s_port_len, (jbyte *) port);

    Xlink_DEBUG_NDK("call void method");
    (*env)->CallVoidMethod(env, _obj, gJniMethod_noSendData, jdata, jaddr, jport);

    (*env)->DeleteLocalRef(env, jdata);
    (*env)->DeleteLocalRef(env, jaddr);
    (*env)->DeleteLocalRef(env, jport);
}


/**
 * 加密数据回调
 */
static jmethodID gJniMethod_encryptData = 0;

void onReceiveEncryptData(int len, unsigned char *data, char *addr, char *port) {

    Xlink_DEBUG_NDK("onReceiveEncryptData");

    if (data == NULL || addr == NULL || port == NULL) {
        Xlink_DEBUG_NDK("data or addr or port ==null");
        return;
    }

    JNIEnv *env = NULL;
    jclass cls = NULL;
    //获取env对象,绑定当前线程
    if ((*javaVM)->AttachCurrentThread(javaVM, &env, NULL) != JNI_OK) {
        return;
    }

    //获取类名
    cls = (*env)->GetObjectClass(env, _obj);
    if (cls == NULL) {
        return;
    }

    gJniMethod_encryptData = (*env)->GetMethodID(env, cls, "onReceiveEncryptData", "([B[B[B)V");

    if (NULL == gJniMethod_encryptData) {
        Xlink_DEBUG_NDK("get onReceiveDecryptData method failed");
        return;
    }
    jbyteArray jdata = (*env)->NewByteArray(env, len);
    (*env)->SetByteArrayRegion(env, jdata, 0, len, (jbyte *) data);

    int s_addr_len = strlen(addr);
    jbyteArray jaddr = (*env)->NewByteArray(env, s_addr_len);
    (*env)->SetByteArrayRegion(env, jaddr, 0, s_addr_len, (jbyte *) addr);


    int s_port_len = strlen(port);
    jbyteArray jport = (*env)->NewByteArray(env, s_port_len);
    (*env)->SetByteArrayRegion(env, jport, 0, s_port_len, (jbyte *) port);

    Xlink_DEBUG_NDK("call void method");
    (*env)->CallVoidMethod(env, _obj, gJniMethod_encryptData, jdata, jaddr, jport);

    (*env)->DeleteLocalRef(env, jdata);
    (*env)->DeleteLocalRef(env, jaddr);
    (*env)->DeleteLocalRef(env, jport);
}

/**
 * 解密数据回调
 * @param data
 */
static jmethodID gJniMethod_decryptData = 0;

void onReceiveDecryptData(int len, unsigned char *data, char *addr, char *port) {

    Xlink_DEBUG_NDK("onReceiveDecryptData");

    if (data == NULL || addr == NULL || port == NULL) {
        Xlink_DEBUG_NDK("data or addr or port ==null");
        return;
    }

    JNIEnv *env = NULL;
    jclass cls = NULL;
    //获取env对象,绑定当前线程
    if ((*javaVM)->AttachCurrentThread(javaVM, &env, NULL) != JNI_OK) {
        return;
    }
    //获取类名
    cls = (*env)->GetObjectClass(env, _obj);
    if (cls == NULL) {
        return;
    }
    gJniMethod_decryptData = (*env)->GetMethodID(env, cls, "onReceiveDecryptData", "([B[B[B)V");
    if (NULL == gJniMethod_decryptData) {
        Xlink_DEBUG_NDK("get onReceiveDecryptData method failed");
        return;
    }
    jbyteArray jdata = (*env)->NewByteArray(env, len);
    (*env)->SetByteArrayRegion(env, jdata, 0, len, (jbyte *) data);

    int s_addr_len = strlen(addr);
    jbyteArray jaddr = (*env)->NewByteArray(env, s_addr_len);
    (*env)->SetByteArrayRegion(env, jaddr, 0, s_addr_len, (jbyte *) addr);


    int s_port_len = strlen(port);
    jbyteArray jport = (*env)->NewByteArray(env, s_port_len);
    (*env)->SetByteArrayRegion(env, jport, 0, s_port_len, (jbyte *) port);

    Xlink_DEBUG_NDK("call void method");
    (*env)->CallVoidMethod(env, _obj, gJniMethod_decryptData, jdata, jaddr, jport);

    (*env)->DeleteLocalRef(env, jdata);
    (*env)->DeleteLocalRef(env, jaddr);
    (*env)->DeleteLocalRef(env, jport);

    // (*javaVM)->DetachCurrentThread(javaVM);
}

jstring stoJstring(JNIEnv *env, const char *pat) {
    Xlink_DEBUG_NDK("env:%p, str:%s", env, pat);
    jclass strClass = (*env)->FindClass(env, "Ljava/lang/String;");
    jmethodID ctorID = (*env)->GetMethodID(env, strClass, "<init>", "([BLjava/lang/String;)V");
    jbyteArray bytes = (*env)->NewByteArray(env, strlen(pat));
    (*env)->SetByteArrayRegion(env, bytes, 0, strlen(pat), (jbyte *) pat);
    jstring encoding = (*env)->NewStringUTF(env, "utf-8");
    return (jstring) (*env)->NewObject(env, strClass, ctorID, bytes, encoding);
}


/**
 * 消息通知
 * @param type
 * @param data
 */
void onEventNotify(int type, int len, unsigned char *data, char *addr) {

    JNIEnv *env = NULL;
    jclass cls = NULL;
    //获取env对象,绑定当前线程
    if ((*javaVM)->AttachCurrentThread(javaVM, &env, NULL) != JNI_OK) {
        return;
    }
    //获取类名
    cls = (*env)->GetObjectClass(env, _obj);
    if (cls == NULL) {
        return;
    }

    int s_addr_len = strlen(addr);
    jbyteArray jaddr = (*env)->NewByteArray(env, s_addr_len);
    (*env)->SetByteArrayRegion(env, jaddr, 0, s_addr_len, (jbyte *) addr);

    gJniMethod_encryptData = (*env)->GetMethodID(env, cls, "onEventNotify", "(I[B[B)V");

    jbyteArray ba = (*env)->NewByteArray(env, len);
    (*env)->SetByteArrayRegion(env, ba, 0, len, (jbyte *) data);

    (*env)->CallVoidMethod(env, _obj, gJniMethod_encryptData, (jint) type,
                           ba, jaddr);//,env->NewStringUTF(data)

    (*env)->DeleteLocalRef(env, ba);
    (*env)->DeleteLocalRef(env, jaddr);
}