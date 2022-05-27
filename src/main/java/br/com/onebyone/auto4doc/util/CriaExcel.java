package br.com.onebyone.auto4doc.util;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import java.util.List;

@Slf4j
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
        Cell empresa = row.createCell(cellnum++);
        empresa.setCellValue("Cnpj Empresa");
        Cell estabelecimento = row.createCell(cellnum++);
        estabelecimento.setCellValue("Cnpj Estabelecimento");
        Cell prestador = row.createCell(cellnum++);
        prestador.setCellValue("Cnpj Prestador");
        Cell numeroNota = row.createCell(cellnum++);
        numeroNota.setCellValue("Numero da Nota");
        Cell serie = row.createCell(cellnum++);
        serie.setCellValue("Serie");
        Cell deducao =row.createCell(cellnum++);
        deducao.setCellValue("Deducao");
        Cell valorServico =row.createCell(cellnum++);
        valorServico.setCellValue("Valor do Servico");
        Cell dhEmissao =row.createCell(cellnum++);
        dhEmissao.setCellValue("Data de Emissao");
        Cell descricao =row.createCell(cellnum++);
        descricao.setCellValue("Descricao");
        Cell codigoServico =row.createCell(cellnum++);
        codigoServico.setCellValue("Codigo do Servico");
        Cell cancelada =row.createCell(cellnum++);
        cancelada.setCellValue("Cancelada");
        Cell issRetido =row.createCell(cellnum++);
        issRetido.setCellValue("Iss retido");
        Cell aliqIss =row.createCell(cellnum++);
        aliqIss.setCellValue("Aliquota Iss");
        Cell valorIss =row.createCell(cellnum++);
        valorIss.setCellValue("Valor Iss");
        Cell valorPis =row.createCell(cellnum++);
        valorPis.setCellValue("Valor Pis");
        Cell valorCofins =row.createCell(cellnum++);
        valorCofins.setCellValue("Valor Cofins");
        Cell valorCsll =row.createCell(cellnum++);
        valorCsll.setCellValue("Valor Csll");
        Cell valorIrrf =row.createCell(cellnum++);
        valorIrrf.setCellValue("Valor Irff");
        Cell valorInss =row.createCell(cellnum++);
        valorInss.setCellValue("Valor Inss");
        Cell serieRps =row.createCell(cellnum++);
        serieRps.setCellValue("Serie RPS");
        Cell rps =row.createCell(cellnum++);
        rps.setCellValue("RPS");
        Cell codigoVerificacao =row.createCell(cellnum);
        codigoVerificacao.setCellValue("Codigo de Verificacao");

        rownum = 1;
        for (NotaFiscalEntity notaFiscal : notas) {
            row = sheetNotas.createRow(rownum++);
            cellnum = 0;
            idNota = row.createCell(cellnum++);
            idNota.setCellValue(notaFiscal.getIdNota());
            empresa = row.createCell(cellnum++);
            empresa.setCellValue(notaFiscal.getEmpresaEstabelecimento().getId().getEmpresa().getCnpjCpfEmp());
            estabelecimento = row.createCell(cellnum++);
            estabelecimento.setCellValue(notaFiscal.getEmpresaEstabelecimento().getId().getEstabelecimento().getCnpjCpfEst());
            prestador = row.createCell(cellnum++);
            prestador.setCellValue(notaFiscal.getEmpresaPrestador().getId().getPrestador().getCnpjCpfPrest());
            numeroNota = row.createCell(cellnum++);
            numeroNota.setCellValue(notaFiscal.getNumeroNota());
            serie = row.createCell(cellnum++);
            serie.setCellValue(notaFiscal.getSerie());
            deducao =row.createCell(cellnum++);
            deducao.setCellValue(notaFiscal.getDeducao());
            valorServico =row.createCell(cellnum++);
            valorServico.setCellValue(notaFiscal.getValorServico());
            dhEmissao =row.createCell(cellnum++);
            dhEmissao.setCellValue(notaFiscal.getDhEmissao().toString());
            descricao =row.createCell(cellnum++);
            descricao.setCellValue(notaFiscal.getDescricao());
            codigoServico =row.createCell(cellnum++);
            codigoServico.setCellValue(notaFiscal.getCodigoServico());
            cancelada =row.createCell(cellnum++);
            cancelada.setCellValue(notaFiscal.getCancelada());
            issRetido =row.createCell(cellnum++);
            issRetido.setCellValue(notaFiscal.getIssRetido());
            aliqIss =row.createCell(cellnum++);
            aliqIss.setCellValue(notaFiscal.getAliqIss());
            valorIss =row.createCell(cellnum++);
            valorIss.setCellValue(notaFiscal.getValorIss());
            valorPis =row.createCell(cellnum++);
            valorPis.setCellValue(notaFiscal.getValorPis());
            valorCofins =row.createCell(cellnum++);
            valorCofins.setCellValue(notaFiscal.getValorCofins());
            valorCsll =row.createCell(cellnum++);
            valorCsll.setCellValue(notaFiscal.getValorCsll());
            valorIrrf =row.createCell(cellnum++);
            valorIrrf.setCellValue(notaFiscal.getValorIrrf());
            valorInss =row.createCell(cellnum++);
            valorInss.setCellValue(notaFiscal.getValorInss());
            serieRps =row.createCell(cellnum++);
            serieRps.setCellValue(notaFiscal.getSerieRps());
            rps =row.createCell(cellnum++);
            rps.setCellValue(notaFiscal.getRps());
            codigoVerificacao =row.createCell(cellnum);
            codigoVerificacao.setCellValue(notaFiscal.getCodigoVerificacao());

        }

        try {
            File file = new File(fileName);
            FileOutputStream out = new FileOutputStream(file);
            workbook.write(out);
            out.close();
            return file;
        } catch (IOException e) {
            log.error(e.getMessage());
        }
        return null;
    }
}
