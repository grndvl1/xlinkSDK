/*
#include <stdio.h>
#include <stdlib.h>  
#include <string.h>  
#include <errno.h>  
#include <sys/types.h>  
#include <sys/socket.h>  
#include <netinet/in.h>  
#include <sys/ioctl.h> 
#include <net/if.h>
#include <pthread.h>
#include <signal.h>
#include "../xlink/xlink_system.h"
#include "../xlink/xlink_type.h"
#include "../xlink/xlink_data.h"
#include "../xlink/xsdk_config.h"
#include "debug.h" 
#include "dtls.h"
#include "tinydtls.h"
#include "dtls_config.h"
#include "dtls_time.h"
#include "sha2.h"
#include "session.h"
#include "../tinydtls/session.h"

//Xlink SDK变量定义
XLINK_USER_CONFIG user_config;
static unsigned char Xlink_SDK_isRun = 0;
#define  DTLS_ON  1
//tinyDTLS
static dtls_context_t *dtls_context;
static char buf[200];
static size_t len = 0;
struct sockaddr_in servaddr;
struct sockaddr_in clienaddr;
struct sockaddr_in recaddr;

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
    int i;
    printf("read_from_peer buflen=%d,data=", len);
    for (i = 0; i < len; i++)
        printf("%02X", data[i]);

    */
/* echo incoming application data *//*

    //dtls_write(ctx, session, data, len);
    return 0;
}

static int
send_to_peer(struct dtls_context_t *ctx,
             session_t *session, uint8 *data, size_t len) {
    int i = 0;
    int *p = NULL;
    int sock, sendlen;
    printf("send_to_peer buflen=%d,data=%s\n", len, data);

    p = (int) dtls_get_app_data(ctx);
    sock = *p;
    printf("p  = %d\n", *p);

    for (i = 0; i < len; i++) {
        //printf("%02X",data[i]);
    }
    sendlen = sendto(sock, data, len, 0, (struct sockaddr *) &clienaddr, sizeof(clienaddr));
    //sendlen = sendto(sock, data, len,0,(struct sockaddr*)&session->addr.sin,sizeof(session->addr.sin));
    {
        printf("sendlen = %d\n", sendlen);
    }
    //清空能接收到更加多的数据
    //memset(&session->addr.sin,0, sizeof(session->addr.sin));
    return len;
}

#ifdef DTLS_PSK
*/
/* This function is the "key store" for tinyDTLS. It is called to
 * retrieve a key for the given identity within this particular
 * session. *//*

static int
get_psk_info(struct dtls_context_t *ctx, const session_t *session,
	     dtls_credentials_type_t type,
	     const unsigned char *id, size_t id_len,
	     unsigned char *result, size_t result_length) {

  struct keymap_t {
    unsigned char *id;
    size_t id_length;
    unsigned char *key;
    size_t key_length;
  } psk[3] = {
    { (unsigned char *)"Client_identity", 15,
      (unsigned char *)"secretPSK", 9 },
    { (unsigned char *)"default identity", 16,
      (unsigned char *)"\x11\x22\x33", 3 },
    { (unsigned char *)"\0", 2,
      (unsigned char *)"", 1 }
  };

  if (type != DTLS_PSK_KEY) {
    return 0;
  }

  if (id) {
    int i;
    for (i = 0; i < sizeof(psk)/sizeof(struct keymap_t); i++) {
      if (id_len == psk[i].id_length && memcmp(id, psk[i].id, id_len) == 0) {
	if (result_length < psk[i].key_length) {
	  printf("buffer too small for PSK");
	  return dtls_alert_fatal_create(DTLS_ALERT_INTERNAL_ERROR);
	}

	memcpy(result, psk[i].key, psk[i].key_length);
	return psk[i].key_length;
      }
    }
  }

  return dtls_alert_fatal_create(DTLS_ALERT_DECRYPT_ERROR);
}
#endif */
/* DTLS_PSK *//*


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
#endif */
/* DTLS_ECC *//*

dtls_handler_t cb = {
        .write = send_to_peer,
        .read  = read_from_peer,
        .event = NULL,
#ifdef DTLS_PSK
        .get_psk_info = get_psk_info,
#endif */
/* DTLS_PSK *//*

#ifdef DTLS_ECC
.get_ecdsa_key = get_ecdsa_key,
    .verify_ecdsa_key = verify_ecdsa_key
#endif */
/* DTLS_ECC *//*

};

static void
try_send(struct dtls_context_t *ctx, session_t *dst) {
    int res;
    res = dtls_write(ctx, dst, (uint8 *) buf, len);
    if (res >= 0) {
        memmove(buf, buf + res, len - res);
        len -= res;
    }
}

static void
handle_stdin() {
    if (fgets(buf + len, sizeof(buf) - len, stdin))
        len += strlen(buf + len);
}

*/
/* stolen from libcoap: *//*

static int
resolve_address(const char *server, struct sockaddr *dst) {

    struct addrinfo *res, *ainfo;
    struct addrinfo hints;
    static char addrstr[256];
    char ipstr[20];
    int error;
    printf("server:%s\n", server);
    memset(addrstr, 0, sizeof(addrstr));
    if (server && strlen(server) > 0)
        memcpy(addrstr, server, strlen(server));
    else
        memcpy(addrstr, "localhost", 9);

    printf("addrstr:%s\n", addrstr);
    memset((char *) &hints, 0, sizeof(hints));
    hints.ai_socktype = SOCK_DGRAM;
    hints.ai_family = AF_UNSPEC;

    error = getaddrinfo(addrstr, "", &hints, &res);

    if (error != 0) {
        fprintf(stderr, "getaddrinfo: %s\n", gai_strerror(error));
        return error;
    }

    for (ainfo = res; ainfo != NULL; ainfo = ainfo->ai_next) {

        switch (ainfo->ai_family) {
            case AF_INET6:
            case AF_INET: {
                memcpy(dst, ainfo->ai_addr, ainfo->ai_addrlen);
                //add to  get the ip
                printf("get the ip!\n");
                return ainfo->ai_addrlen;

            }
            default:
                printf("ai_family err!\n");
        }
    }
#if 0
    for (ainfo = res; ainfo != NULL; ainfo = ainfo->ai_next) {
    inet_ntop(AF_INET,
    &(((struct sockaddr_in *)(ainfo->ai_addr))->sin_addr),
    ipstr, 20);
    printf("%s\n", ipstr);
    }
    printf("return the addrln\n");
    return ainfo->ai_addrlen;
#endif

    freeaddrinfo(res);
    return -1;
}

static int
dtls_handle_read(struct dtls_context_t *ctx) {
    int fd;
    session_t session;
#define MAX_READ_BUF 2000
    static uint8 buf[MAX_READ_BUF];
    int len;

    fd = *(int *) dtls_get_app_data(ctx);

    if (!fd)
        return -1;

    memset(&session, 0, sizeof(session_t));
    session.size = sizeof(session.addr);
    len = recvfrom(fd, buf, MAX_READ_BUF, 0,
                   &session.addr.sa, &session.size);

    if (len < 0) {
        perror("recvfrom");
        return -1;
    } else {
        //dtls_dsrv_log_addr(DTLS_LOG_DEBUG, "peer", &session);
        dtls_debug_dump("bytes from peer", buf, len);
    }

    return dtls_handle_message(ctx, &session, buf, len);
}

#define DTLS_CLIENT_CMD_CLOSE "client:close"
#define DTLS_CLIENT_CMD_RENEGOTIATE "client:renegotiate"

//监听APP内网udp扫描广播线程，用于APP内网设备发现使用
void *Xlink_Work_udp_server_scan_thread(void *var) {
    printf("udp scan start1\r\n");
    fd_set rfds, wfds;
    struct timeval timeout;
    int sockfd;

    socklen_t clilen_t;
    int sendbuflen = 0;
    char sendbuf[1024];
    int reuse = 1;
    int ret = -1;
    int i = 0;
    int result, res;
    session_t dst;
    printf("udp scan start2..\n");
    char send_buf[] = "hello! I am LiangFei whoes SNO=06060734";

    bzero(&clienaddr, sizeof(clienaddr));
    clienaddr.sin_family = AF_INET;
    clienaddr.sin_addr.s_addr = htonl(INADDR_ANY);
    clienaddr.sin_port = htons(59871);

    sockfd = socket(AF_INET, SOCK_DGRAM, 0);
    printf("sockfd = %d\n", sockfd);
    if (0 > sockfd) {
        printf("socket err\n");
    }
    setsockopt(sockfd, SOL_SOCKET, SO_REUSEADDR, &reuse, sizeof(reuse));//设置套接字属性为重用bin


    //clilen_t = sizeof(recaddr);
    printf("udp scan start3.\n");
    dtls_init();
    printf("dtls_init ok\n");
    dtls_context = dtls_new_context(&sockfd);
    if (!dtls_context) {
        printf("dtls_context new err\n");
        exit(-1);
    }
    printf("dtls_context new ok\n");
    dtls_set_handler(dtls_context, &cb);
    printf("dtls_set_handler new ok\n");
    //dst param
    memset(&dst, 0, sizeof(session_t));
    */
/* resolve destination address where server should be sent *//*

    res = resolve_address(&clienaddr.sin_addr.s_addr, &dst.addr.sa);
    if (res < 0) {
        dtls_emerg("failed to resolve address\n");
        exit(-1);
    }
    dst.size = res;

    */
/* use port number from command line when specified or the listen
    port, otherwise *//*

    dst.addr.sin.sin_port = clienaddr.sin_port;

    printf("dtls_connect run\n");
    if (0 > dtls_connect(dtls_context, &dst)) {
        printf("dtls_connect err.\n");
    }
    else {
        printf("dtls_connect ok.\n");
    }
    while (1) {
        FD_ZERO(&rfds);
        FD_SET(sockfd, &rfds);
        FD_SET(fileno(stdin), &rfds);
        timeout.tv_sec = 5;
        timeout.tv_usec = 0;

        result = select(sockfd + 1, &rfds, 0, 0, &timeout);

        if (result < 0) {        */
/* error *//*

            if (errno != EINTR)
                perror("select");
        }
        else if (result == 0) {    */
/* timeout *//*

            perror("timeout");
            //sendto(sockfd, send_buf, strlen(send_buf),0,(struct sockaddr*)&servaddr,sizeof(servaddr));
        }
        else {            */
/* ok *//*

            if (FD_ISSET(sockfd, &rfds)) {
                printf("get read:\n");
                dtls_handle_read(dtls_context);
            }
            else if (FD_ISSET(fileno(stdin), &rfds)) {
                handle_stdin();
            }
        }
#if 1
        if (len) {
            if (len >= strlen(DTLS_CLIENT_CMD_CLOSE) &&
                !memcmp(buf, DTLS_CLIENT_CMD_CLOSE, strlen(DTLS_CLIENT_CMD_CLOSE))) {
                printf("client: closing connection\n");
                dtls_close(dtls_context, &dst);
                len = 0;
            }
            else if (len >= strlen(DTLS_CLIENT_CMD_RENEGOTIATE) &&
                     !memcmp(buf, DTLS_CLIENT_CMD_RENEGOTIATE,
                             strlen(DTLS_CLIENT_CMD_RENEGOTIATE))) {
                printf("client: renegotiate connection\n");
                dtls_renegotiate(dtls_context, &dst);
                len = 0;
            }
            else {
                try_send(dtls_context, &dst);
            }
        }
#endif
    }

    dtls_free_context(dtls_context);
    exit(0);
}

*/
/**
  * @brief:main start
  * @param:none
  * @retval:int,always 0
  *//*

int main(void) {
    printf("main start.\r\n");


    int ret;
    void *result;

    pthread_t udpid;
    ret = pthread_create(&udpid, NULL, (void *) Xlink_Work_udp_server_scan_thread, NULL);
    if (ret != 0) {
        printf("Create Xlink_Work_udp_server_scan_thread error!");
        exit(1);
    }
    pthread_join(udpid, NULL);
    printf("main done.\r\n");
    //return 0;
}
*/
