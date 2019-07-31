//
//  OC_Interface.h
//  GCDSock_DTLS_TEST
//
//  Created by 黄 庆超 on 2017/3/17.
//  Copyright © 2017年 黄 庆超. All rights reserved.
//

#import <Foundation/Foundation.h>

@protocol OCInterfaceDelegate <NSObject>

-(void)dtlsSendData:(int)sock withIP:(NSString *)ip withPort:(int)port withData:(NSData *)data;

-(void)dtlsRecvData:(int)sock withIP:(NSString *)ip withPort:(int)port withData:(NSData *)data;

-(void)dtlsEventWithIP:(NSString *)ip withPort:(UInt16)port withCode:(UInt16)code;

@end

@class GCDAsyncUdpSocket;

@interface OC_Interface : NSObject

-(int)initDtlsWithSock:(GCDAsyncUdpSocket *)sock withDelegate:(id <OCInterfaceDelegate>)delegate;

-(BOOL)isConnectingWithIP:(NSString *)ip withPort:(int)port;

-(BOOL)connectWithIP:(NSString *)ip withPort:(int)port;

-(void)sendDataWithIP:(NSString *)ip withPort:(int)port withData:(NSData *)data;

-(void)recvDataWithIP:(NSString *)ip withPort:(int)port withData:(NSData *)data;

-(int)freePeerWithIP:(NSString *)ip withPort:(int)port;

-(int)freeContext;

@end
