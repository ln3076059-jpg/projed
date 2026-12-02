package com.hospital.dto;

public class NameCountDto {
    private String name;
    private long count;

    public NameCountDto() {}

    public NameCountDto(String name, long count) {
        this.name = name;
        this.count = count;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
}
