package org.apache.rat.tools;

import org.apache.rat.api.RatException;
import org.junit.jupiter.api.Test;

import java.io.IOException;

public class DocumentationTest {
    @Test
    void documentionTest() throws IOException, RatException {

        Documentation.main(new String[]{"--xml"});
    }
}
