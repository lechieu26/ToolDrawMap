package com.girlkun.tool.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Quản lý cấu hình đường dẫn dữ liệu (Server Data) và file config cho Tool.
 * Đảm bảo đường dẫn luôn là tương đối khi có thể.
 */
public class PathConfig {
    private static final String TOOL_CONFIG_FILE = "tool_config.properties";
    private static final String DEFAULT_DATA_PATH = "data/data";
    private static final String DEFAULT_CONFIG_PATH = "data/data/config/config.properties";

    private static String dataPath = DEFAULT_DATA_PATH;
    private static String configPath = DEFAULT_CONFIG_PATH;
    private static boolean initialized = false;

    static {
        init();
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        File configFile = new File(TOOL_CONFIG_FILE);
        if (configFile.exists()) {
            try (FileInputStream fis = new FileInputStream(configFile);
                 InputStreamReader isr = new InputStreamReader(fis, "UTF-8")) {
                Properties props = new Properties();
                props.load(isr);
                String loadedData = props.getProperty("data.path");
                String loadedConfig = props.getProperty("config.path");

                if (loadedData != null && !loadedData.trim().isEmpty()) {
                    dataPath = normalizePath(loadedData.trim());
                }
                if (loadedConfig != null && !loadedConfig.trim().isEmpty()) {
                    configPath = normalizePath(loadedConfig.trim());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            // Nếu đường dẫn cấu hình cũ không còn tồn tại (ví dụ đổi thư mục/máy), tự động dò lại đường dẫn tương đối hợp lệ
            if (!isValidDataDir(dataPath)) {
                String fallbackData = findExistingDataPath();
                if (fallbackData != null) {
                    dataPath = fallbackData;
                    if (!new File(configPath).isFile()) {
                        String fallbackConfig = findExistingConfigPath(fallbackData);
                        if (fallbackConfig != null) {
                            configPath = fallbackConfig;
                        }
                    }
                    saveToolConfig(dataPath, configPath);
                }
            }
        } else {
            String fallbackData = findExistingDataPath();
            if (fallbackData != null) {
                dataPath = fallbackData;
                String fallbackConfig = findExistingConfigPath(fallbackData);
                if (fallbackConfig != null) {
                    configPath = fallbackConfig;
                }
            }
            saveToolConfig(dataPath, configPath);
        }
    }

    private static boolean isValidDataDir(String path) {
        if (path == null || path.trim().isEmpty()) {
            return false;
        }
        return new File(path, "map/tile_set_info").isFile();
    }

    private static String findExistingDataPath() {
        String[] candidates = {
            DEFAULT_DATA_PATH,
            "../SERVER_NRO/data"
        };
        for (String candidate : candidates) {
            if (isValidDataDir(candidate)) {
                return normalizePath(candidate);
            }
        }
        return null;
    }

    private static String findExistingConfigPath(String resolvedDataPath) {
        String[] candidates = {
            resolvedDataPath + "/config/config.properties",
            resolvedDataPath + "/config.properties",
            resolvedDataPath + "/../Config.properties",
            resolvedDataPath + "/../config.properties"
        };
        for (String candidate : candidates) {
            File f = new File(candidate);
            if (f.isFile()) {
                return normalizePath(toRelativePath(f.getAbsolutePath()));
            }
        }
        return null;
    }

    /**
     * Chuyển đường dẫn bất kỳ thành đường dẫn tương đối so với thư mục chạy Tool.
     */
    public static String toRelativePath(String absolutePath) {
        if (absolutePath == null || absolutePath.trim().isEmpty()) {
            return "";
        }
        try {
            Path base = Paths.get(".").toAbsolutePath().normalize();
            Path target = Paths.get(absolutePath).toAbsolutePath().normalize();

            if (base.getRoot() != null && base.getRoot().equals(target.getRoot())) {
                Path relative = base.relativize(target);
                String relStr = relative.toString().replace('\\', '/');
                return relStr.isEmpty() ? "." : relStr;
            }
        } catch (Exception e) {
            // Ignored
        }
        return normalizePath(absolutePath);
    }

    public static String normalizePath(String path) {
        if (path == null) {
            return "";
        }
        String normalized = path.replace('\\', '/');
        while (normalized.endsWith("/") && normalized.length() > 1) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    public static synchronized String getDataPath() {
        if (!initialized) {
            init();
        }
        return dataPath;
    }

    public static synchronized void setDataPath(String path) {
        dataPath = normalizePath(toRelativePath(path));
    }

    public static synchronized String getConfigPath() {
        if (!initialized) {
            init();
        }
        return configPath;
    }

    public static synchronized void setConfigPath(String path) {
        configPath = normalizePath(toRelativePath(path));
    }

    public static synchronized void saveToolConfig(String newDataPath, String newConfigPath) {
        setDataPath(newDataPath);
        setConfigPath(newConfigPath);

        Properties props = new Properties();
        props.setProperty("data.path", dataPath);
        props.setProperty("config.path", configPath);

        try (FileOutputStream fos = new FileOutputStream(TOOL_CONFIG_FILE);
             OutputStreamWriter osw = new OutputStreamWriter(fos, "UTF-8")) {
            props.store(osw, "ToolDrawMap Configuration");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
