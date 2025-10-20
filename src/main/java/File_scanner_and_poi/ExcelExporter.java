package File_scanner_and_poi;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class ExcelExporter {

    private static final String[] HEADERS = {"文件名", "路径", "大小(字节)", "修改时间", "类型"};

    // 导出Excel
    public static void exportToExcel(List<FileInfo> files, String outputPath) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream outputStream = new FileOutputStream(outputPath)
        ) {

            // 创建分页 x 2
            createSheet(workbook, "所有文件", files);
            createSheet(workbook, "文本/图片文件",
                    files.stream().
                            filter(f -> f.getType().equals("txt") || f.getType().equals("jpg"))
                            .toList()
            );

            // 写入xls
            workbook.write(outputStream);
        }
    }

    // 创建sheet
    private static void createSheet(Workbook workbook, String sheetName, List<FileInfo> files) {
        Sheet sheet = workbook.createSheet(sheetName);

        // 1.创建表头
        Row header = sheet.createRow(0);
        CellStyle headerStyle = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        headerStyle.setFont(font);

        // 设置表头样式
        for (int i = 0; i < HEADERS.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(HEADERS[i]);
            cell.setCellStyle(headerStyle);
        }

        // 2.填充数据
        int rowNum = 1;
        for (FileInfo file : files) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(file.getName());
            row.createCell(1).setCellValue(file.getPath());
            row.createCell(2).setCellValue(file.getSize());
            row.createCell(3).setCellValue(file.getUpdateTime());
            row.createCell(4).setCellValue(file.getType());
        }

        // 3.调整列宽
        for (int i = 0; i < HEADERS.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}