package feveid.common.csv;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CsvTest {

    @Test
    void cell_quotesAndEscapes() {
        assertThat(Csv.cell(null)).isEqualTo("\"\"");
        assertThat(Csv.cell("Nguyễn, An")).isEqualTo("\"Nguyễn, An\"");
        assertThat(Csv.cell("Nói \"chào\"")).isEqualTo("\"Nói \"\"chào\"\"\"");
    }

    // CSV injection: ô bắt đầu bằng ký tự công thức được thêm ' để Excel coi là chữ
    @Test
    void cell_neutralizesFormulas() {
        assertThat(Csv.cell("=1+1")).isEqualTo("\"'=1+1\"");
        assertThat(Csv.cell("+84912345678")).isEqualTo("\"'+84912345678\"");
        assertThat(Csv.cell("-5")).isEqualTo("\"'-5\"");
        assertThat(Csv.cell("@SUM(A1)")).isEqualTo("\"'@SUM(A1)\"");
        assertThat(Csv.cell("An=1")).isEqualTo("\"An=1\"");
    }

    @Test
    void file_hasBomHeaderAndCrlfRows() {
        StringBuilder csv = Csv.start("A,B");
        Csv.appendRow(csv, "1", null);

        assertThat(new String(Csv.toBytes(csv), StandardCharsets.UTF_8)).isEqualTo("﻿A,B\r\n\"1\",\"\"\r\n");
    }
}
