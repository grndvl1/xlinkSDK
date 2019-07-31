//
//  OC_Interface.m
//  GCDSock_DTLS_TEST
//
//  Created by 黄 庆超 on 2017/3/17.
//  Copyright © 2017年 黄 庆超. All rights reserved.
//

#import "OC_Interface.h"
#import "C_Interface.h"

#import "StartDTLS.h"

#import "GCDAsyncUdpSocket.h"

@implementation OC_Interface

static id<OCInterfaceDelegate> _delegate;

-(instancetype)init{
    if (self = [super init]) {
        _delegate = NULL;
    }
    return self;
}

-(int)initDtlsWithSock:(GCDAsyncUdpSocket *)sock withDelegate:(id <OCInterfaceDelegate>)delegate{
    _delegate = delegate;
    return initDtls(sock.socketFD);
}

-(BOOL)isConnectingWithIP:(NSString *)ip withPort:(int)port
{
    const char *i = [ip UTF8String];
    return !isConnecting(i, port);
}

-(BOOL)connectWithIP:(NSString *)ip withPort:(int)port{
    
    const char *i = [ip UTF8String];
    
    return dtlsConnect(i, port);
}

-(void)sendDataWithIP:(NSString *)ip withPort:(int)port withData:(NSData *)data{
    
    const char *i = [ip UTF8String];

    // sendData needs a writable buffer per tinydtls decls.
    NSMutableData *mutableData = [data mutableCopy];
    NSUInteger dl = mutableData.length;
    unsigned char *d = dl > 0 ? mutableData.mutableBytes : NULL;

    sendData(i, port, d, dl);
}

-(void)recvDataWithIP:(NSString *)ip withPort:(int)port withData:(NSData *)data{
    
    const char *i = [ip UTF8String];

    // recvData needs a writable buffer per tinydtls decls.
    NSMutableData *mutableData = [data mutableCopy];
    NSUInteger dl = mutableData.length;
    unsigned char *d = dl > 0 ? mutableData.mutableBytes : NULL;

    recvData(i, port, d, dl);
}

int c_dtls_send(int sock, const char *ip, int port, const void *data, size_t len){
    
    if (sock < 0) {
        return -1;
    }
    
    if (!_delegate || ![_delegate respondsToSelector:@selector(dtlsSendData:withIP:withPort:withData:)]) {
        return -1;
    }
    
    NSData *d = [[NSData alloc] initWithBytes:data length:len];
    NSString *i = [NSString stringWithUTF8String:ip];
    [_delegate dtlsSendData:sock withIP:i withPort:port withData:d];
    return 0;
    
}

int c_dtls_recv(int sock, const char *ip, int port, const void *data, size_t len){
    
    if (sock < 0) {
        return -1;
    }

    if (!_delegate || ![_delegate respondsToSelector:@selector(dtlsRecvData:withIP:withPort:withData:)]) {
        return -1;
    }
    
    NSData *d = [[NSData alloc] initWithBytes:data length:len];
    NSString *i = [NSString stringWithUTF8String:ip];
    [_delegate dtlsRecvData:sock withIP:i withPort:port withData:d];
    return 0;
    
}

int c_dtls_event(const char *ip, unsigned short port, unsigned short code){
    
    if (!_delegate || ![_delegate respondsToSelector:@selector(dtlsEventWithIP:withPort:withCode:)]) {
        return -1;
    }
    
    NSString *i = [NSString stringWithUTF8String:ip];
    
    [_delegate dtlsEventWithIP:i withPort:port withCode:code];
    
    return code;
}

-(int)freePeerWithIP:(NSString *)ip withPort:(int)port{
    
    const char *i = [ip UTF8String];
    
    return freePeer(i, port);
}

-(int)freeContext{
    return freeContext();
}

@end
