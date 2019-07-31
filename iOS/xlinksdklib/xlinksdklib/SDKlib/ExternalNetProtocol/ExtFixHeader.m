//
//  ExtFixHeader.m
//  XLinkSdk
//
//  Created by xtmac02 on 15/1/12.
//  Copyright (c) 2015年 xtmac02. All rights reserved.
//

#import "ExtFixHeader.h"
#import "ExtHeader.h"
#import "PipePacket.h"


@implementation ExtFixHeader

-(instancetype)initWithVersion:(UInt8)version withHeaderInfo:(UInt8)headerInfo withData:(NSData *)data{
    if (self = [super init]) {
        _version = version;
        _headerInfo = headerInfo;
        _data = data;
    }
    return self;
}

-(NSData *)getPacketData{
    NSMutableData *data = [NSMutableData data];
    
    UInt8 headerInfo = _headerInfo;
    if (_version >= 3) {
        headerInfo |= _version;
    }
    
    [data appendBytes:&headerInfo length:1];
    
    UInt32 len = htonl(_data.length);
    [data appendBytes:&len length:4];
    
    [data appendData:_data];
    
    return [NSData dataWithData:data];
}

@end
