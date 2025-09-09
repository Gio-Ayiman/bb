package pro.bakoai.apipvittransaction.utils;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class PsigCsvExporter {
  public Path export(String baseName, List<String[]> rows, Path outDir) throws IOException {
    Files.createDirectories(outDir);
    Path csv = outDir.resolve(baseName);
    try (var writer = Files.newBufferedWriter(csv);
         var printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder().setDelimiter(';').get())) {
      // entêtes simples
      printer.printRecord("REFERENCE", "TC", "AMOUNT", "CURRENCY", "STATUS", "ERROR_TYPE");
      for (String[] r : rows) printer.printRecord((Object[]) r);
    }
    return csv;
  }
}