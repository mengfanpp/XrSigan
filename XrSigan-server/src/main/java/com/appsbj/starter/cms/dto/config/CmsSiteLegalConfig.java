package com.appsbj.starter.cms.dto.config;

public class CmsSiteLegalConfig {

    private Integer copyrightStartYear = 2014;
    private Integer copyrightEndYear;
    private String icpNumber;
    private String icpLink;
    private String policeRecord;
    private String policeLink;

    public Integer getCopyrightStartYear() { return copyrightStartYear; }
    public void setCopyrightStartYear(Integer copyrightStartYear) { this.copyrightStartYear = copyrightStartYear; }
    public Integer getCopyrightEndYear() { return copyrightEndYear; }
    public void setCopyrightEndYear(Integer copyrightEndYear) { this.copyrightEndYear = copyrightEndYear; }
    public String getIcpNumber() { return icpNumber; }
    public void setIcpNumber(String icpNumber) { this.icpNumber = icpNumber; }
    public String getIcpLink() { return icpLink; }
    public void setIcpLink(String icpLink) { this.icpLink = icpLink; }
    public String getPoliceRecord() { return policeRecord; }
    public void setPoliceRecord(String policeRecord) { this.policeRecord = policeRecord; }
    public String getPoliceLink() { return policeLink; }
    public void setPoliceLink(String policeLink) { this.policeLink = policeLink; }
}
