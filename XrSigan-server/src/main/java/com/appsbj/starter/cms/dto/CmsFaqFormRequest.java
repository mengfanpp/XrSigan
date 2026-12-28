package com.appsbj.starter.cms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CmsFaqFormRequest {

    @NotBlank(message = "问题不能为空")
    @Size(max = 500)
    private String question;

    @NotBlank(message = "回答不能为空")
    private String answer;

    @Size(max = 100)
    private String category;

    private Integer sortOrder = 0;

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
