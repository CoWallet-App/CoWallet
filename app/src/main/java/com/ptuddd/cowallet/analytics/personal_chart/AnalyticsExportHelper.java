
package com.ptuddd.cowallet.analytics.personal_chart;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AnalyticsExportHelper {

    private AnalyticsExportHelper() {
    }

    // ==============================
    // XUẤT FILE CSV
    // ==============================

    public static void exportCsv(
            Context context,
            String fileName,
            String content
    ) {
        if (context == null) return;

        try {
            String name = normalizeFileName(fileName, ".csv");

            // BOM giúp Excel đọc tiếng Việt không bị lỗi font
            byte[] bom = new byte[]{
                    (byte) 0xEF,
                    (byte) 0xBB,
                    (byte) 0xBF
            };

            byte[] data = content.getBytes(StandardCharsets.UTF_8);

            saveFile(context, name, "text/csv", outputStream -> {
                outputStream.write(bom);
                outputStream.write(data);
            });

        } catch (Exception e) {
            showError(context, e);
        }
    }

    // ==============================
    // XUẤT FILE PDF
    // ==============================

    public static void exportPdf(
            Context context,
            String fileName,
            String title,
            String content
    ) {
        if (context == null) return;

        PdfDocument document = new PdfDocument();

        try {
            String name = normalizeFileName(fileName, ".pdf");

            Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            titlePaint.setColor(0xFFC94380);
            titlePaint.setTextSize(22);
            titlePaint.setTypeface(
                    Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            );

            Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(0xFF71364F);
            textPaint.setTextSize(12);

            Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            linePaint.setColor(0xFFF0B7CF);
            linePaint.setStrokeWidth(2);

            int pageWidth = 595;
            int pageHeight = 842;
            int margin = 42;

            int pageNumber = 1;
            int y = 0;

            PdfDocument.Page page = null;
            Canvas canvas = null;

            String[] lines = content.split("\\n", -1);

            for (int i = 0; i < lines.length + 1; i++) {

                // Tạo trang mới khi cần
                if (page == null || y > pageHeight - margin) {

                    if (page != null) {
                        document.finishPage(page);
                    }

                    PdfDocument.PageInfo pageInfo =
                            new PdfDocument.PageInfo.Builder(
                                    pageWidth,
                                    pageHeight,
                                    pageNumber
                            ).create();

                    page = document.startPage(pageInfo);
                    canvas = page.getCanvas();

                    y = margin;

                    if (pageNumber == 1) {
                        canvas.drawText(
                                title == null ? "BAO CAO TAI CHINH" : title,
                                margin,
                                y,
                                titlePaint
                        );

                        y += 30;

                        canvas.drawText(
                                "Ngay xuat: " + getCurrentDate(),
                                margin,
                                y,
                                textPaint
                        );

                        y += 18;

                        canvas.drawLine(
                                margin,
                                y,
                                pageWidth - margin,
                                y,
                                linePaint
                        );

                        y += 28;
                    } else {
                        canvas.drawText(
                                "BAO CAO TAI CHINH - Trang " + pageNumber,
                                margin,
                                y,
                                textPaint
                        );

                        y += 30;
                    }

                    pageNumber++;
                }

                if (i < lines.length) {
                    String line = lines[i];

                    // Chia dòng dài để không tràn khỏi trang
                    int maxWidth = pageWidth - margin * 2;

                    while (!line.isEmpty()) {
                        int count = textPaint.breakText(
                                line,
                                true,
                                maxWidth,
                                null
                        );

                        if (count <= 0) break;

                        String part = line.substring(0, count);

                        canvas.drawText(
                                part,
                                margin,
                                y,
                                textPaint
                        );

                        line = line.substring(count);
                        y += 20;

                        if (y > pageHeight - margin) break;
                    }

                    if (line.isEmpty()) {
                        y += 3;
                    }
                }
            }

            if (page != null) {
                document.finishPage(page);
            }

            saveFile(context, name, "application/pdf", document::writeTo);

        } catch (Exception e) {
            showError(context, e);
        } finally {
            document.close();
        }
    }

    // ==============================
    // LƯU FILE VÀO THIẾT BỊ
    // ==============================

    private interface FileWriter {
        void write(OutputStream outputStream) throws Exception;
    }

    private static void saveFile(
            Context context,
            String fileName,
            String mimeType,
            FileWriter writer
    ) throws Exception {

        OutputStream outputStream;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
            values.put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/CoWallet"
            );

            Uri uri = context.getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
            );

            if (uri == null) {
                throw new Exception("Không tạo được file");
            }

            outputStream = context.getContentResolver()
                    .openOutputStream(uri);

        } else {

            File directory = new File(
                    context.getExternalFilesDir(
                            Environment.DIRECTORY_DOWNLOADS
                    ),
                    "CoWallet"
            );

            if (!directory.exists() && !directory.mkdirs()) {
                throw new Exception("Không tạo được thư mục lưu file");
            }

            File file = new File(directory, fileName);
            outputStream = new FileOutputStream(file);
        }

        if (outputStream == null) {
            throw new Exception("Không mở được file để ghi");
        }

        try (OutputStream stream = outputStream) {
            writer.write(stream);
            stream.flush();
        }

        Toast.makeText(
                context,
                "Đã xuất file: " + fileName,
                Toast.LENGTH_LONG
        ).show();
    }

    // ==============================
    // HÀM HỖ TRỢ
    // ==============================

    private static String normalizeFileName(
            String fileName,
            String extension
    ) {
        if (fileName == null || fileName.trim().isEmpty()) {
            fileName = "CoWallet_Report_" + getTimeStamp();
        }

        fileName = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");

        if (!fileName.toLowerCase(Locale.ROOT).endsWith(extension)) {
            fileName += extension;
        }

        return fileName;
    }

    private static String getCurrentDate() {
        return new SimpleDateFormat(
                "dd/MM/yyyy HH:mm",
                Locale.getDefault()
        ).format(new Date());
    }

    private static String getTimeStamp() {
        return new SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.getDefault()
        ).format(new Date());
    }

    private static void showError(Context context, Exception e) {
        Toast.makeText(
                context,
                "Xuất file thất bại: " + e.getMessage(),
                Toast.LENGTH_LONG
        ).show();
    }
}
