package utils;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

/**
 * JSON test data and mock payload utilities for TestNG {@code @DataProvider} and Playwright route mocking.
 */
public final class DataProviderUtil {

    private static final Gson GSON = new Gson();

    private DataProviderUtil() {
    }

    /**
     * Reads a JSON array of objects into {@code Object[][]} where each row holds a {@code HashMap<String, String>}.
     *
     * @param filePath relative path (e.g. {@code src/test/resources/testdata/loginData.json} or {@code testdata/loginData.json})
     * @return TestNG-compatible two-dimensional data array
     */
    public static Object[][] getJsonDataToMap(String filePath) {
        Type listType = new TypeToken<List<HashMap<String, String>>>() {
        }.getType();

        List<HashMap<String, String>> dataList;
        try (Reader reader = openReader(filePath)) {
            dataList = GSON.fromJson(reader, listType);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read JSON test data from: " + filePath, e);
        }

        if (dataList == null || dataList.isEmpty()) {
            throw new IllegalStateException("Test data JSON is empty: " + filePath);
        }

        Object[][] result = new Object[dataList.size()][1];
        for (int i = 0; i < dataList.size(); i++) {
            result[i][0] = dataList.get(i);
        }
        return result;
    }

    /**
     * Reads raw JSON content as a UTF-8 string for API route mocking or payload inspection.
     */
    public static String readJsonPayload(String filePath) {
        try (InputStream stream = openStream(filePath)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read JSON payload from: " + filePath, e);
        }
    }

    private static Reader openReader(String filePath) throws IOException {
        return new InputStreamReader(openStream(filePath), StandardCharsets.UTF_8);
    }

    private static InputStream openStream(String filePath) throws IOException {
        Path directPath = Path.of(filePath);
        if (Files.exists(directPath)) {
            return Files.newInputStream(directPath);
        }

        String normalized = filePath.replace("\\", "/");
        if (normalized.startsWith("src/test/resources/")) {
            normalized = normalized.substring("src/test/resources/".length());
        }

        InputStream resourceStream = DataProviderUtil.class.getClassLoader().getResourceAsStream(normalized);
        if (resourceStream != null) {
            return resourceStream;
        }

        throw new IOException("Could not find file on filesystem or classpath: " + filePath);
    }
}
