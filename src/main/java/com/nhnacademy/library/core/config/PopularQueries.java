package com.nhnacademy.library.core.config;

import lombok.Getter;

/**
 * 인기 검색어 상수
 *
 * 자주 검색되는 질문들을 정의합니다.
 */
@Getter
public enum PopularQueries {
    JAVA_BOOKS("자바 책 추천"),
    PYTHON_BOOKS("파이썬 입문책"),
    DATABASE_BOOKS("데이터베이스 공부책"),
    SPRING_BOOKS("스프링 부트 교재"),
    ALGORITHM_BOOKS("알고리즘 문제집"),
    FRONTEND_BOOKS("프론트엔드 개발책"),
    AI_BOOKS("인공지능 입문"),
    CLANGUAGE_BOOKS("C언어 기초");

    private final String query;

    PopularQueries(String query){
        this.query = query;
    }
}
