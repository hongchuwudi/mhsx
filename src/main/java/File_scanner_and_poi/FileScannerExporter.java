package File_scanner_and_poi;

import java.util.List;

public class FileScannerExporter {
    public static void main(String[] args) {
        // 配置路径
        String scanPath = "D:\\01_program\\50_idea_project\\mhsx";
        String excelPath = "file_scan_report.xlsx";

        try {
            // 1. 扫描文件
            List<FileInfo> files = FileScanner.scanFiles(scanPath);

            // 2. 导出到Excel
            ExcelExporter.exportToExcel(files, excelPath);

            // 3.完成提示汇总信息
            System.out.println("扫描完成--共找到 " + files.size() + " 个文件");
            System.out.println("报表已保存至: " + excelPath);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}