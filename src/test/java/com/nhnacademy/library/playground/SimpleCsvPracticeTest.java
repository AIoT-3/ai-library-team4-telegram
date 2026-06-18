package com.nhnacademy.library.playground;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleCsvPracticeTest {

    @Test
    @DisplayName("직접 만든 test.csv의 헤더와 데이터를 읽는다")
    void readTestCsv() throws Exception {
        try (
                Reader reader = new InputStreamReader(
                        getClass().getResourceAsStream("/test.csv"),
                        StandardCharsets.UTF_8
                );
                CSVParser parser = CSVFormat.DEFAULT.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .get()
                        .parse(reader)
        ) {
            List<CSVRecord> records = parser.getRecords();

            assertThat(records).hasSize(2);
            assertThat(records.getFirst().get("ISBN")).isEqualTo("9791165930377");
            assertThat(records.getFirst().get("TITLE")).isEqualTo("Java의정석");
            assertThat(records.getFirst().get("AUTHOR")).isEqualTo("남궁성");
        }
    }
}
