package com.ptuddd.cowallet.utility.export;

import android.content.Context;

import com.ptuddd.cowallet.core.model.Transaction;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Xuất báo cáo giao dịch ra file CSV (utility/export/ — TV4 phụ trách).
 */
public final class ExportHelper {

    private ExportHelper() {
    }

    public static File exportTransactionsToCsv(Context context, String fileName, List<Transaction> items) throws IOException {
        File outFile = new File(context.getExternalFilesDir(null), fileName);
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write("Ngay,Loai,SoTienVND,GhiChu\n");
            for (Transaction t : items) {
                String safeNote = t.note != null ? t.note.replace("\"", "\"\"") : "";
                writer.write(String.format("%s,%s,%d,\"%s\"\n",
                        t.transactionDate != null ? t.transactionDate : "",
                        t.type != null ? t.type : "",
                        t.amount,
                        safeNote));
            }
        }
        return outFile;
    }
}
