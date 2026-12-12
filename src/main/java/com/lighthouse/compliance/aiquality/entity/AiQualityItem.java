package com.lighthouse.compliance.aiquality.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "ai_quality_item")
public class AiQualityItem {

    @EmbeddedId
    private AiQualityItemKey id;

    private String role;
    private String language;
    private String question;
    private String metric;
    private String scope;
    private String expected;
    private String actual;
    private Boolean matched;
    private String evidence;

    @Builder
    private AiQualityItem(AiQualityItemKey id, String role, String language, String question, String metric, String scope,
            String expected, String actual, Boolean matched, String evidence) {
        this.id = id;
        this.role = role;
        this.language = language;
        this.question = question;
        this.metric = metric;
        this.scope = scope;
        this.expected = expected;
        this.actual = actual;
        this.matched = matched;
        this.evidence = evidence;
    }
}
