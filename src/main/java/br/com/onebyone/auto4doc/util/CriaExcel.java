package br.com.onebyone.auto4doc.util;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class CriaExcel{

    private static final String fileName = "novo.xls";

    public File criaFile(List<NotaFiscalEntity> notas){
        HSSFWorkbook workbook = new HSSFWorkbook();
        HSSFSheet sheetNotas = workbook.createSheet("NotasFiscais");

        int rownum = 0;
        for (NotaFiscalEntity notaFiscal : notas) {
            Row row = sheetNotas.createRow(rownum++);
            int cellnum = 0;
            Cell idNota = row.createCell(cellnum++);
            idNota.setCellValue(notaFiscal.getIdNota());
            Cell prestador = row.createCell(cellnum++);
            prestador.setCellValue(notaFiscal.getPrestador());
            Cell tomador = row.createCell(cellnum++);
            tomador.setCellValue(notaFiscal.getTomador());
            Cell numeroNota = row.createCell(cellnum++);
            numeroNota.setCellValue(notaFiscal.getNumeroNota());
            Cell serie = row.createCell(cellnum++);
            serie.setCellValue(notaFiscal.getSerie());
            Cell valor =row.createCell(cellnum++);
            valor.setCellValue(notaFiscal.getValor());
        }

        try {
            File file = new File(fileName);
            FileOutputStream out = new FileOutputStream(file);
            workbook.write(out);
            out.close();
            System.out.println("Arquivo Excel criado com sucesso!");
            return file;
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            System.out.println("Arquivo não encontrado!");
        } catch (IOException e) {
            e.printStackTrace();
            System.out.println("Erro na edição do arquivo!");
        }
        return null;
    }

}
