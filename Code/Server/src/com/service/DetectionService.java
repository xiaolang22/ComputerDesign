package com.service;

import com.dto.DetectionResult;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import jakarta.servlet.ServletContext;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 视频目标检测业务逻辑
 * 调用 Python YOLO 脚本对视频逐帧检测，缓存检测结果
 */
public class DetectionService {

    private static final Gson gson = new Gson();

    /** 检测结果缓存：videoFileName -> DetectionResult */
    private final Map<String, DetectionResult> cache = new ConcurrentHashMap<>();

    /** 检测状态缓存：videoFileName -> 状态描述 */
    private final Map<String, String> statusMap = new ConcurrentHashMap<>();

    private final String detectionDir;
    private final String uploadsDir;
    private final String dataDir;
    private final String modelPath;

    public DetectionService(ServletContext ctx) {
        // web 应用部署根目录
        String realPath = ctx.getRealPath("/");
        this.uploadsDir = new File(realPath, "uploads").getAbsolutePath();
        this.dataDir = new File(realPath, "data").getAbsolutePath();
        this.detectionDir = new File(realPath, "detection").getAbsolutePath();
        this.modelPath = new File(detectionDir, "best.pt").getAbsolutePath();
    }

    /**
     * 获取 uploads 目录下的视频文件列表
     */
    public java.util.List<String> listVideos() {
        java.util.List<String> videos = new java.util.ArrayList<>();
        File dir = new File(uploadsDir);
        if (!dir.exists() || !dir.isDirectory()) {
            return videos;
        }
        File[] files = dir.listFiles((d, name) -> {
            String lower = name.toLowerCase();
            return lower.endsWith(".mp4") || lower.endsWith(".avi")
                    || lower.endsWith(".mov") || lower.endsWith(".mkv");
        });
        if (files != null) {
            for (File f : files) {
                videos.add(f.getName());
            }
        }
        java.util.Collections.sort(videos);
        return videos;
    }

    /**
     * 运行检测或返回缓存结果
     * @param videoFileName 视频文件名
     * @return 检测结果
     */
    public DetectionResult detect(String videoFileName) throws Exception {
        // 1. 检查缓存
        DetectionResult cached = cache.get(videoFileName);
        if (cached != null) {
            return cached;
        }

        // 2. 检查磁盘上是否有之前生成的检测结果文件
        File resultFile = getResultFile(videoFileName);
        if (resultFile.exists()) {
            try (Reader reader = new InputStreamReader(
                    new FileInputStream(resultFile), StandardCharsets.UTF_8)) {
                DetectionResult result = gson.fromJson(reader, DetectionResult.class);
                if (result != null && "success".equals(result.getStatus())) {
                    cache.put(videoFileName, result);
                    return result;
                }
            }
        }

        // 3. 运行 Python 检测脚本
        return runPythonDetection(videoFileName, resultFile);
    }

    /**
     * 获取检测状态
     */
    public String getStatus(String videoFileName) {
        if (cache.containsKey(videoFileName)) {
            return "COMPLETED";
        }
        return statusMap.getOrDefault(videoFileName, "PENDING");
    }

    private DetectionResult runPythonDetection(String videoFileName, File resultFile) throws Exception {
        File videoFile = new File(uploadsDir, videoFileName);
        if (!videoFile.exists()) {
            throw new FileNotFoundException("视频文件不存在: " + videoFileName);
        }

        statusMap.put(videoFileName, "RUNNING");

        String pythonScript = new File(detectionDir, "detect_video.py").getAbsolutePath();

        // 构建命令：[python] detect_video.py <video> <model> <output>
        String[] pythonCmd = findPythonCommand();
        java.util.List<String> cmd = new java.util.ArrayList<>();
        for (String part : pythonCmd) cmd.add(part);
        cmd.add(pythonScript);
        cmd.add(videoFile.getAbsolutePath());
        cmd.add(modelPath);
        cmd.add(resultFile.getAbsolutePath());
        ProcessBuilder pb = new ProcessBuilder(cmd);

        // 设置工作目录为 detection 目录（便于 Python 找到 yaml 等相对路径引用）
        pb.directory(new File(detectionDir));
        pb.redirectErrorStream(true);

        Process process = pb.start();

        // 读取输出
        StringBuilder output = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                output.append(line);
            }
        }

        int exitCode = process.waitFor();

        // 解析输出
        if (exitCode == 0) {
            try {
                // 尝试解析 Python 脚本的输出
                String outStr = output.toString().trim();
                if (!outStr.isEmpty()) {
                    Type mapType = new TypeToken<Map<String, Object>>() {}.getType();
                    Map<String, Object> summary = gson.fromJson(outStr, mapType);
                    if (summary != null && "success".equals(summary.get("status"))) {
                        // Python 执行成功，读取生成的 JSON 文件
                        try (Reader reader = new InputStreamReader(
                                new FileInputStream(resultFile), StandardCharsets.UTF_8)) {
                            DetectionResult result = gson.fromJson(reader, DetectionResult.class);
                            if (result != null && "success".equals(result.getStatus())) {
                                cache.put(videoFileName, result);
                                statusMap.put(videoFileName, "COMPLETED");
                                return result;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                // 解析失败，尝试读取结果文件
            }
        }

        // 如果结果文件已生成，尝试读取
        if (resultFile.exists()) {
            try (Reader reader = new InputStreamReader(
                    new FileInputStream(resultFile), StandardCharsets.UTF_8)) {
                DetectionResult result = gson.fromJson(reader, DetectionResult.class);
                if (result != null && "success".equals(result.getStatus())) {
                    cache.put(videoFileName, result);
                    statusMap.put(videoFileName, "COMPLETED");
                    return result;
                }
            }
        }

        // 检测失败
        statusMap.put(videoFileName, "ERROR");
        throw new RuntimeException("目标检测执行失败 (exitCode=" + exitCode + "): " + output.toString());
    }

    private File getResultFile(String videoFileName) {
        // 用视频文件名（不含扩展名）作为结果文件名
        String baseName = videoFileName;
        int dot = videoFileName.lastIndexOf('.');
        if (dot > 0) {
            baseName = videoFileName.substring(0, dot);
        }
        return new File(dataDir, "detections/" + baseName + ".json");
    }

    /**
     * 读取 detection/conda_env.txt 中的 conda 环境名，构造 Python 命令。
     * 如果未配置则回退到 PATH 中的 python。
     */
    private String[] findPythonCommand() {
        // 尝试读取 conda 环境配置文件
        File envFile = new File(detectionDir, "conda_env.txt");
        if (envFile.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(envFile), StandardCharsets.UTF_8))) {
                String envName = br.readLine();
                if (envName != null && !envName.trim().isEmpty()) {
                    envName = envName.trim();
                    // 用 conda run 跨环境执行
                    String[] condaCmd = {"conda", "run", "-n", envName, "python"};
                    // 测试 conda 是否可用（加 --version 后 Python 会立即退出）
                    String[] testCmd = {"conda", "run", "-n", envName, "python", "--version"};
                    Process p = new ProcessBuilder(testCmd)
                            .redirectErrorStream(true).start();
                    int code = p.waitFor();
                    if (code == 0) {
                        return condaCmd;
                    }
                }
            } catch (Exception ignored) { }
        }

        // 回退到 PATH 中的 python
        String[] candidates = {"python3", "py", "python"};
        for (String cmd : candidates) {
            try {
                Process p = new ProcessBuilder(cmd, "--version")
                        .redirectErrorStream(true).start();
                int code = p.waitFor();
                if (code == 0) {
                    return new String[]{cmd};
                }
            } catch (Exception ignored) { }
        }
        return new String[]{"python"};
    }
}
