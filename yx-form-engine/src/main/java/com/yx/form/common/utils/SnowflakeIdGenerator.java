package com.yx.form.common.utils;

/**
 * 分布式雪花 ID 生成器
 * <p>
 * 结构（64 bit）：
 * 1 bit 符号位 | 41 bit 时间戳 | 10 bit 机器 ID | 12 bit 序列号
 * </p>
 *
 * @author YX
 */
public class SnowflakeIdGenerator {

    /** 起始时间戳 (2024-01-01 00:00:00 UTC) */
    private static final long EPOCH = 1704067200000L;

    /** 机器 ID 位数 */
    private static final long MACHINE_ID_BITS = 10L;

    /** 序列号位数 */
    private static final long SEQUENCE_BITS = 12L;

    /** 机器 ID 最大值 (1023) */
    private static final long MAX_MACHINE_ID = ~(-1L << MACHINE_ID_BITS);

    /** 序列号最大值 (4095) */
    private static final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);

    /** 机器 ID 左移位数 */
    private static final long MACHINE_ID_SHIFT = SEQUENCE_BITS;

    /** 时间戳左移位数 */
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + MACHINE_ID_BITS;

    /** 机器 ID，默认为 1 */
    private static long machineId = 1L;

    /** 序列号 */
    private static long sequence = 0L;

    /** 上次生成 ID 的时间戳 */
    private static long lastTimestamp = -1L;

    private SnowflakeIdGenerator() {
    }

    /**
     * 设置机器 ID
     *
     * @param id 机器 ID（0 ~ 1023）
     */
    public static synchronized void setMachineId(long id) {
        if (id < 0 || id > MAX_MACHINE_ID) {
            throw new IllegalArgumentException("机器 ID 必须在 0 ~ " + MAX_MACHINE_ID + " 之间");
        }
        machineId = id;
    }

    /**
     * 生成下一个雪花 ID
     *
     * @return 雪花 ID
     */
    public static synchronized long nextId() {
        long currentTimestamp = System.currentTimeMillis();

        if (currentTimestamp < lastTimestamp) {
            throw new RuntimeException("时钟回拨，拒绝生成 ID，回拨时间: " + (lastTimestamp - currentTimestamp) + " ms");
        }

        if (currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                currentTimestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = currentTimestamp;

        return ((currentTimestamp - EPOCH) << TIMESTAMP_SHIFT)
                | (machineId << MACHINE_ID_SHIFT)
                | sequence;
    }

    /**
     * 等待下一毫秒
     */
    private static long waitNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
