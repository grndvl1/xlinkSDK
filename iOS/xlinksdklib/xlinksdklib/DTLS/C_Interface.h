//
//  OCInterface.h
//  GCDSock_DTLS_TEST
//
//  Created by 黄 庆超 on 2017/3/17.
//  Copyright © 2017年 黄 庆超. All rights reserved.
//

#ifndef C_Interface_h
#define C_Interface_h

int c_dtls_send(int sock, const char *ip, int port, const void *data, size_t len);

int c_dtls_recv(int sock, const char *ip, int port, const void *data, size_t len);

int c_dtls_event(const char *ip, unsigned short port, unsigned short code);

#endif /* OCInterface_h */
