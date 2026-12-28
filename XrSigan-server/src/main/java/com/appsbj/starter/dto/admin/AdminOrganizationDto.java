package com.appsbj.starter.dto.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AdminOrganizationDto {
    private UUID id;
    private String name;
    private String orgCode;
    private String orgType;
    private String orgTypeLabel;
    private UUID parentId;
    private String parentName;
    private String manager;
    private String phone;
    private String email;
    private String address;
    private Integer sortOrder;
    private String remarks;
    private List<AdminOrganizationDto> children = new ArrayList<>();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }
    public String getOrgType() { return orgType; }
    public void setOrgType(String orgType) { this.orgType = orgType; }
    public String getOrgTypeLabel() { return orgTypeLabel; }
    public void setOrgTypeLabel(String orgTypeLabel) { this.orgTypeLabel = orgTypeLabel; }
    public UUID getParentId() { return parentId; }
    public void setParentId(UUID parentId) { this.parentId = parentId; }
    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }
    public String getManager() { return manager; }
    public void setManager(String manager) { this.manager = manager; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public List<AdminOrganizationDto> getChildren() { return children; }
    public void setChildren(List<AdminOrganizationDto> children) { this.children = children; }
}
