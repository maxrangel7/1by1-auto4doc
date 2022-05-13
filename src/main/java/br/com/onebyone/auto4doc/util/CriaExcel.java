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
        Row row = sheetNotas.createRow(rownum);
        int cellnum = 0;
        Cell idNota = row.createCell(cellnum++);
        idNota.setCellValue("IdNota");
        Cell prestador = row.createCell(cellnum++);
        prestador.setCellValue("Cnpj Prestador");
        Cell tomador = row.createCell(cellnum++);
        tomador.setCellValue("Cnpj Tomador");
        Cell numeroNota = row.createCell(cellnum++);
        numeroNota.setCellValue("Numero da Nota");
        Cell serie = row.createCell(cellnum++);
        serie.setCellValue("Serie");
        Cell valor =row.createCell(cellnum++);
        valor.setCellValue("Valor da Nota");
        Cell deducao =row.createCell(cellnum++);
        deducao.setCellValue("Deducao");
        Cell valorServico =row.createCell(cellnum++);
        valorServico.setCellValue("Valor do Servico");
        Cell dhEmissao =row.createCell(cellnum++);
        dhEmissao.setCellValue("Data de Emissao");
        Cell formaPagamento =row.createCell(cellnum++);
        formaPagamento.setCellValue("Forma de Pagamento");
        Cell descricao =row.createCell(cellnum++);
        descricao.setCellValue("Descricao");
        Cell codigoServico =row.createCell(cellnum++);
        codigoServico.setCellValue("Codigo do Servico");
        Cell cancelada =row.createCell(cellnum++);
        cancelada.setCellValue("Cancelada");
        Cell codigoVerificacao =row.createCell(cellnum++);
        codigoVerificacao.setCellValue("Codigo de Verificacao");

        rownum = 1;
        for (NotaFiscalEntity notaFiscal : notas) {
            row = sheetNotas.createRow(rownum++);
            cellnum = 0;
            idNota = row.createCell(cellnum++);
            idNota.setCellValue(notaFiscal.getIdNota());
            prestador = row.createCell(cellnum++);
            prestador.setCellValue(notaFiscal.getPrestador());
            tomador = row.createCell(cellnum++);
            tomador.setCellValue(notaFiscal.getTomador());
            numeroNota = row.createCell(cellnum++);
            numeroNota.setCellValue(notaFiscal.getNumeroNota());
            serie = row.createCell(cellnum++);
            serie.setCellValue(notaFiscal.getSerie());
            valor =row.createCell(cellnum++);
            valor.setCellValue(notaFiscal.getValor());
            deducao =row.createCell(cellnum++);
            deducao.setCellValue(notaFiscal.getDeducao());
            valorServico =row.createCell(cellnum++);
            valorServico.setCellValue(notaFiscal.getValorServico());
            dhEmissao =row.createCell(cellnum++);
            dhEmissao.setCellValue(notaFiscal.getDhEmissao().toString());
                    //.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            formaPagamento =row.createCell(cellnum++);
            formaPagamento.setCellValue(notaFiscal.getFormaPagamento());
            descricao =row.createCell(cellnum++);
            descricao.setCellValue(notaFiscal.getDescricao());
            codigoServico =row.createCell(cellnum++);
            codigoServico.setCellValue(notaFiscal.getCodigoServico());
            cancelada =row.createCell(cellnum++);
            cancelada.setCellValue(notaFiscal.getCancelada());
            codigoVerificacao =row.createCell(cellnum++);
            codigoVerificacao.setCellValue(notaFiscal.getCodigoVerificacao());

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
