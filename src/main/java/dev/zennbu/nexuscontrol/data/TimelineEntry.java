package dev.zennbu.nexuscontrol.data;

public record TimelineEntry(String actor, String event, String detail, long timestamp, String source) { }
