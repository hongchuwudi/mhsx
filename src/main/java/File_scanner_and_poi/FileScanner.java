package File_scanner_and_poi;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

public class FileScanner {

    // 扫描文件方法,返回文件信息列表
    public static List<FileInfo> scanFiles(String rootPath) throws IOException {
        List<FileInfo> fileList = new ArrayList<>(); // 文件列表
        Path root = Paths.get(rootPath);             // 文件夹路径

        // 使用 try-with-resources 确保 Stream 被正确关闭
        try (Stream<Path> pathStream = Files.walk(root)) {
            pathStream.filter(Files::isRegularFile)  // 只处理普通文件
                    .forEach(file -> {
                        try {
                            FileInfo fileInfo = createFileInfo(file);
                            fileList.add(fileInfo);
                        } catch (Exception e) {
                            System.err.println("无法访问文件: " + file);
                        }
                    });
        }  // 自动调用 pathStream.close()
        return fileList;
    }

    // 创建FileInfo对象
    private static FileInfo createFileInfo(Path file) throws IOException {
        // 获取文件名并进行处理
        String fileName = file.getFileName().toString();
        String filePath = file.toAbsolutePath().toString();
        long size = Files.size(file);

        // 获取修改时间
        FileTime updateTime = Files.getLastModifiedTime(file);
        String timeStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                .format(new Date(updateTime.toMillis()));

        // 获取文件类型
        int dotIndex = fileName.lastIndexOf(".");
        String type =(dotIndex == -1) ?
                "无扩展名" :
                fileName.substring(dotIndex + 1).toLowerCase();

        // 返回文件信息
        return FileInfo.builder()
                .name(fileName)
                .path(filePath)
                .size(size)
                .updateTime(timeStr)
                .type(type)
                .build();
    }
}