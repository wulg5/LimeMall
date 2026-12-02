package com.limemall.common;

import java.time.LocalDateTime;
import java.time.ZoneId;

public final class BusinessTime {
    private BusinessTime() {}

    public static Long toEpochMillis(LocalDateTime time) {
        return time == null ? null : time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
