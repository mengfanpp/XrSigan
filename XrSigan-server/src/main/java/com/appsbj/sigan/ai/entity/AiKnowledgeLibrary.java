package com.appsbj.sigan.ai.entity;

import com.appsbj.sigan.base.entity.BaseObj;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "ai_knowledge_libraries")
public class AiKnowledgeLibrary extends BaseObj {

    public static final String DEFAULT_CODE = "default";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @Column(nullable = false, length = 64, unique = true)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    /** JSON 数组字符串，如 ["docs"] */
    // 不能只用 @Lob：PostgreSQL 下会存成大对象 OID，事务外读取会失败
    @Lob
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "extra_dirs", columnDefinition = "TEXT")
    private String extraDirsJson;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getExtraDirsJson() {
        return extraDirsJson;
    }

    public void setExtraDirsJson(String extraDirsJson) {
        this.extraDirsJson = extraDirsJson;
    }
}
