//
//  StartDTLS.c
//  GCDSock_DTLS_TEST
//
//  Created by 黄 庆超 on 2017/3/17.
//  Copyright © 2017年 黄 庆超. All rights reserved.
//

#include <stdio.h>
#include <stdbool.h>
#include <dispatch/dispatch.h>

#pragma clang diagnostic push
#pragma clang diagnostic ignored "-Weverything"
#include "dtls.h"
#pragma clang diagnostic pop

#pragma mark - Vectors DTLS calls through our own c_dtls_* API
#include "C_Interface.h"


#pragma mark - Acts as DTLS handler (tinydtls's dtls_handler_t)
static int
read_from_peer(struct dtls_context_t *ctx,
               session_t *session, uint8 *data, size_t len) {
    int i;
    int sock;
    printf("read_from_peer buflen=%zu,data=\n",len);
    
    for (i = 0; i < len; i++)
        printf("%02X", data[i]);
    
    sock = (int)dtls_get_app_data(ctx);
    
    if (c_dtls_recv(sock, inet_ntoa(session->addr.sin.sin_addr), htons(session->addr.sin.sin_port), data, len) < 0) {
        return 0;
    }

    // (jeremy-w/2017-08-14)FIXME: Narrowing conversion: size_t => int
    // hsoi 2018-08-03 - adding cast to quiet the compiler; still needs proper fix tho.
    return (int)len;
}

/**
* Called from dtls_handle_message() to send DTLS packets over the
* network. The callback function must use the network interface
* denoted by session->ifindex to send the data.
*
* @param ctx  The current DTLS context.
* @param session The session object, including the address of the
*              remote peer where the data shall be sent.
* @param buf  The data to send.
* @param len  The actual length of @p buf.
* @return The callback function must return the number of bytes
*         that were sent, or a value less than zero to indicate an
*         error.
*/
static int
send_to_peer(struct dtls_context_t *ctx,
             session_t *session, uint8 *data, size_t len) {
    printf("send_to_peer buflen=%zu,data=\n",len);

    int sock = (int)dtls_get_app_data(ctx);

    // (jeremy-w/2017-08-14)FIXME: This ultimately gets handed off to a delegate with void return, so we totally just pretend we actually sent all the data.
    if (c_dtls_send(sock, inet_ntoa(session->addr.sin.sin_addr), htons(session->addr.sin.sin_port), data, len) < 0) {
        return 0;
    }

    // (jeremy-w/2017-08-14)FIXME: Narrowing conversion: size_t => int
    // hsoi 2018-08-03 - adding cast to quiet the compiler; still needs proper fix tho.
    return (int)len;
}

/**
 * The event handler is called when a message from the alert
 * protocol is received or the state of the DTLS session changes.
 *
 * @param ctx     The current dtls context.
 * @param session The session object that was affected.
 * @param level   The alert level or @c 0 when an event ocurred that
 *                is not an alert.
 * @param code    Values less than @c 256 indicate alerts, while
 *                @c 256 or greater indicate internal DTLS session changes.
 * @return ignored
 *
 * @see File <libdtls/alert.h> for DTLS_EVENT and DTLS_ALERT declartions used by @p code.
 */
int tinyDTLS_event(struct dtls_context_t *ctx, session_t *session,
                   dtls_alert_level_t level, unsigned short code) {
//    unsigned char buf[2];
//    buf[0] = code >> 8;
//    buf[1] = code & 0xff;
//    
//    struct sockaddr_in addr;
//    struct sockaddr_in *p;
//    p = (struct sockaddr_in *) &session->addr.sin;
//    addr = *p;
//    char *addrproce = NULL;
//    addrproce = inet_ntoa(addr.sin_addr);
//    onEventNotify((int) level, 2, buf, addrproce);
    //printf("code = %d\n",code);
    if (DTLS_EVENT_CONNECTED == code) {
//        Xlink_DEBUG_NDK("DTLS_EVENT_CONNECTED");
    } else if ((DTLS_EVENT_RENEGOTIATE == code) || (DTLS_ALERT_CLOSE_NOTIFY == code)) {
//        Xlink_DEBUG_NDK("dtls_free_peer");
        // dtls_free_peer(ctx->peers);
    }
    
    c_dtls_event(inet_ntoa(session->addr.sin.sin_addr), htons(session->addr.sin.sin_port), code);
    
    return code;
    
}

#ifdef DTLS_PSK

/**
 * This function is the "key store" for tinyDTLS. It is called to
 * retrieve a key for the given identity within this particular
 * session.
 *
 * Called during handshake to get information related to the
 * psk key exchange. The type of information requested is
 * indicated by @p type which will be one of DTLS_PSK_HINT,
 * DTLS_PSK_IDENTITY, or DTLS_PSK_KEY. The called function
 * must store the requested item in the buffer @p result of
 * size @p result_length. On success, the function must return
 * the actual number of bytes written to @p result, of a
 * value less than zero on error. The parameter @p desc may
 * contain additional request information (e.g. the psk_identity
 * for which a key is requested when @p type == @c DTLS_PSK_KEY.
 *
 * @param ctx     The current dtls context.
 * @param session The session where the key will be used.
 * @param type    The type of the requested information.
 * @param desc    Additional request information
 * @param desc_len The actual length of desc.
 * @param result  Must be filled with the requested information.
 * @param result_length  Maximum size of @p result.
 * @return The number of bytes written to @p result or a value
 *         less than zero on error.
 */
static int
get_psk_info(struct dtls_context_t *ctx, const session_t *session,
             dtls_credentials_type_t type,
             const unsigned char *id, size_t id_len,
             unsigned char *result, size_t result_length) {

    struct keymap_t {
        unsigned char *id;
        int id_length;
        unsigned char *key;
        int key_length;
    } psk[3] = {
        {(unsigned char *) "Xlink_Identify",  14,
            (unsigned char *) "secretPSK",    9},
        {(unsigned char *) "default identity", 16,
            (unsigned char *) "\x11\x22\x33", 3},
        {(unsigned char *) "\0",               2,
            (unsigned char *) "",             1}
    };

    switch (type) {
    case DTLS_PSK_HINT:  /* FALLTHROUGH */
    case DTLS_PSK_IDENTITY: {
        struct keymap_t *key = &psk[0];
        bool would_overflow = key->id_length < 0 || result_length < (size_t)key->id_length;
        if (would_overflow) {
            return -1;
        }
        memcpy(result, key->id, key->id_length);

        return key->id_length;
    }
        break;

    case DTLS_PSK_KEY: {
        if (!id) {
            break;
        }

        for (size_t i = 0, e = sizeof(psk)/sizeof(*psk); i < e; ++i) {
            struct keymap_t *key = &psk[i];
            printf("result =%zu  %s  %d\n", i, key->id, key->id_length);
            if ((id_len == key->id_length) && (memcmp(id, key->id, id_len) == 0)) {
                bool would_overflow = key->id_length < 0 || result_length < (size_t)key->id_length;
                if (would_overflow) {
                    return -1;
                }
                memcpy(result, key->key, key->key_length);

                return key->key_length;
            }
        }
    }
        break;
    }

    return dtls_alert_fatal_create(DTLS_ALERT_DECRYPT_ERROR);
}

#endif

#ifdef DTLS_ECC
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
#endif  // defined DTLS_ECC

dtls_handler_t cb = {
    .write = send_to_peer,
    .read  = read_from_peer,
    .event = tinyDTLS_event,

#ifdef DTLS_PSK
    .get_psk_info = get_psk_info,
#endif  // defined DTLS_PSK

#ifdef DTLS_ECC
    .get_ecdsa_key = get_ecdsa_key,
    .verify_ecdsa_key = verify_ecdsa_key
#endif  // defined DTLS_ECC
};


#pragma mark - Ensures all access to the dtls context is single-threaded
static dispatch_queue_t
dtls_context_isolation_queue() {
    static dispatch_queue_t queue;

    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        queue = dispatch_queue_create("com.xlink.dtls.isolation_queue", DISPATCH_QUEUE_SERIAL);

        dispatch_queue_t user_initiated_qos_queue = dispatch_get_global_queue(/*identifier*/QOS_CLASS_USER_INITIATED, /*flags*/0);
        dispatch_set_target_queue(/*of*/queue, /*to_queue*/user_initiated_qos_queue);
    });

    return queue;
}

static dtls_context_t *dtls_context;

int initDtls_locked(int sock);

int isConnecting_locked(const char *ip, int port);

int dtlsConnect_locked(const char *ip, int port);

void sendData_locked(const char *ip, int port, unsigned char *data, size_t len);
void recvData_locked(const char *ip, int port, unsigned char *data, size_t len);

int freePeer_locked(const char *ip, int port);
int freeContext_locked(void);

session_t
getSession(const char *ip, int port)
{
    struct sockaddr_in sin;
    bzero(&sin, sizeof(sin));
    sin.sin_family = AF_INET;
    sin.sin_addr.s_addr = inet_addr(ip);
    sin.sin_port = htons(port);

    session_t session;
    bzero(&session, sizeof(session));

    session.size = sizeof(session);
    session.addr.sin = sin;

    return session;
}


#pragma mark - Exposes a public API to dis/connect and move dtls-protected data
int
initDtls(int sock)
{
    __block int result = 0;
    dispatch_sync(dtls_context_isolation_queue(), ^{
        result = initDtls_locked(sock);
    });
    return result;
}

int
initDtls_locked(int sock)
{
    dtls_init();

    union {
        int sock;
        void *dtls_context;
    } app_data = {
        .sock = sock
    };
    _Static_assert(sizeof(app_data) == sizeof(void*), "|void*| is too small to store a |sock| int directly!");

    dtls_context = dtls_new_context(app_data.dtls_context);
    if (!dtls_context) {
        return -1;
    }

    printf("dtls_context new successful.\n");
    dtls_set_handler(dtls_context, &cb);
    return 0;
}

int
isConnecting(const char *ip, int port)
{
    __block int result = 0;
    dispatch_sync(dtls_context_isolation_queue(), ^{
        result = isConnecting_locked(ip, port);
    });
    return result;
}

int
isConnecting_locked(const char *ip, int port)
{
    session_t session = getSession(ip, port);

    if (dtls_context) {
        dtls_peer_t *peer = dtls_get_peer(dtls_context, &session);
        if (peer != NULL) {
            return 0;
        }else{
            return -1;
        }
    } else {
        return -1;
    }
}

int
dtlsConnect(const char *ip, int port)
{
    __block int result = 0;
    dispatch_sync(dtls_context_isolation_queue(), ^{
        result = dtlsConnect_locked(ip, port);
    });
    return result;
}

int
dtlsConnect_locked(const char *ip, int port)
{
    if (!dtls_context) {
        return -1;
    }

    session_t session = getSession(ip, port);
    return dtls_connect(dtls_context, &session);
}

void
sendData(const char *ip, int port, unsigned char *data, size_t len)
{
    dispatch_sync(dtls_context_isolation_queue(), ^{
        sendData_locked(ip, port, data, len);
    });
}

void
sendData_locked(const char *ip, int port, unsigned char *data, size_t len)
{
    if (!dtls_context) {
        return;
    }

    session_t session = getSession(ip, port);
    dtls_write(dtls_context, &session, data, len);
}

void
recvData(const char *ip, int port, unsigned char *data, size_t len)
{
    dispatch_sync(dtls_context_isolation_queue(), ^{
        recvData_locked(ip, port, data, len);
    });
}

void
recvData_locked(const char *ip, int port, unsigned char *data, size_t len)
{
    if (!dtls_context) {
        return;
    }

    if (!dtls_context->peers) {
        return;
    }

    session_t session = getSession(ip, port);

    // (jeremy-w/2017-08-14)FIXME: Narrowing conversion: size_t => int
    // hsoi 2018-08-03 - adding cast to quiet the compiler; still needs proper fix tho.
    dtls_handle_message(dtls_context, &session, data, (int)len);
}

int
freeContext(void)
{
    __block int result = 0;
    dispatch_sync(dtls_context_isolation_queue(), ^{
        result = freeContext_locked();
    });
    return result;
}

int
freeContext_locked(void)
{
    if (!dtls_context) {
        return 0;
    }

    dtls_free_context(dtls_context);
    dtls_context = NULL;
    return 0;
}

int
freePeer(const char *ip, int port)
{
    __block int result = 0;
    dispatch_sync(dtls_context_isolation_queue(), ^{
        result = freePeer_locked(ip, port);
    });
    return result;
}

int
freePeer_locked(const char *ip, int port)
{
    if (!dtls_context) {
        return -1;
    }

    session_t session = getSession(ip, port);
    dtls_peer_t *peer = dtls_get_peer(dtls_context, &session);
    if (!peer) {
        return -1;
    }

    // Apparently, we only expect to ever have one peer with a given context?
    int result = freeContext_locked();
    return result;
}
