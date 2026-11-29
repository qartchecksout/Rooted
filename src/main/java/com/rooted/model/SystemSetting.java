package com.rooted.model;


public class SystemSetting
{
    private int id;
    private String settingKey;
    private String settingValue;
    private String description;


    public SystemSetting(int id, String settingKey, String settingValue, String description)
    {
        this.id = id;
        setSettingKey(settingKey);
        setSettingValue(settingValue);
        this.description = description;
    }


    public int getId(){ return id;}


    public String getSettingKey(){ return settingKey;}
    public void setSettingKey(String settingKey)
    {
        if(settingKey == null || settingKey.isBlank())
            throw new IllegalArgumentException("Setting key cannot be empty.");

        this.settingKey = settingKey;
    }


    public String getSettingValue(){ return settingValue;}
    public void setSettingValue(String settingValue)
    {
        if(settingValue == null)
            throw new IllegalArgumentException("Setting value cannot be null.");

        this.settingValue = settingValue;
    }


    public String getDescription(){ return description;}
    public void setDescription(String description)
    {
        this.description = description;
    }
}