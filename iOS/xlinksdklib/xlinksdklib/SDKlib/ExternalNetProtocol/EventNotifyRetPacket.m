//
//  EventNotifyRetPacket.m
//  xlinksdklib
//
//  Created by 黄 庆超 on 2016/12/12.
//  Copyright © 2016年 xtmac02. All rights reserved.
//

#import "EventNotifyRetPacket.h"

@implementation EventNotifyRetPacket

-(instancetype)initWithData:(NSData *)data{
    if (self = [super init]) {
        
        [data getBytes:&_notifyFlag range:NSMakeRange(0, 1)];
        
        [data getBytes:&_fromID range:NSMakeRange(1, 4)];
        _fromID = htonl(_fromID);
        
        [data getBytes:&_msgID range:NSMakeRange(5, 2)];
        _msgID = htons(_msgID);
        
        [data getBytes:&_msgType range:NSMakeRange(7, 2)];
        _msgType = htons(_msgType);
        
        _notifyData = [data subdataWithRange:NSMakeRange(9, data.length - 9)];
    }
    return self;
}

- (NSDictionary *)dataDictionary {
    NSData *data = [self.notifyData subdataWithRange:NSMakeRange(2, self.notifyData.length - 2)];
    return [NSJSONSerialization JSONObjectWithData:data options:0 error:nil];
}

@end
