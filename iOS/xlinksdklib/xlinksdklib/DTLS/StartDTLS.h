//
//  StartDTLS.h
//  GCDSock_DTLS_TEST
//
//  Created by 黄 庆超 on 2017/3/17.
//  Copyright © 2017年 黄 庆超. All rights reserved.
//

#ifndef StartDTLS_h
#define StartDTLS_h

int initDtls(int sock);

int isConnecting(const char *ip, int port);

int dtlsConnect(const char *ip, int port);

void sendData(const char *ip, int port, unsigned char *data, size_t len);
void recvData(const char *ip, int port, unsigned char *data, size_t len);

int freePeer(const char *ip, int port);
int freeContext(void);

#endif /* StartDTLS_h */
