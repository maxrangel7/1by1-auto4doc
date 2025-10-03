package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3106200Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4318705Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3106200Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(City3106200Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String dataHoraString = content.get(i + 4);
                    if (dataHoraString.contains("às")) {
                        String dataHora = dataHoraString.replace("às", "");
                        dataHora = dataHora.replaceAll("\\s+", " ");
                        nfse.setDhEmissao(LocalDateTime.parse(dataHora, dateFormat));
                        indexVisited.add(i + 4);
                    } else {
                        String data = content.get(i + 4);
                        String hora = content.get(i + 5).replace("às", "");
                        String dataHora = data + hora;
                        dataHora = dataHora.replaceAll("\\s+", " ");
                        nfse.setDhEmissao(LocalDateTime.parse(dataHora, dateFormat));
                        indexVisited.add(i + 4);
                        indexVisited.add(i + 5);
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setNumeroNota(content.get(i + 1).split(":")[1].replaceAll(" ",""));
                nfse.setCancelada("N");
                nfse.setCodigoVerificacao(content.get(i + 4));
                prestador.setNome(content.get(i + 5));

                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3106200Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.TOMADOR_SERVICOS)) {
                estabelecimento.setNome(content.get(i + 3));
                indexVisited.add(i + 3);

                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3106200Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    // Usa regexpara identificar o CNPJ
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3106200Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3106200Dictionary.SERVICO))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.SERVICO)) {
                String codigoServico = content.get(i + 1).replaceAll("[^0-9]", "");
                String servicoMunicipio = getCodigoServico(codigoServico);
                if (servicoMunicipio != null){
                    nfse.setServico(servicoMunicipio);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.ISS_RETIDO)) {
                double issRetido = convertValueToDouble(content.get(i + 1));
                if (issRetido > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.ALIQUOTA_ISSQN)) {
                if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.VALOR_LIQUIDO_NOTA, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1),0));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3106200Dictionary.VALOR_ISS)) {
                if (normalizeString(content.get(i + 1)).startsWith(City3106200Dictionary.DOCUMENTO_EMITIDO)) continue;
                if (TextSimilarityComparator.findSimilarity(City3106200Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3106200Dictionary.RETENCOES)) {
                String retencoes = content.get(i + 1);
                String[] valoresRetencoes = retencoes.split(" ");

                for (String valor : valoresRetencoes) {
                    valor = valor.trim(); // Remove espaços em branco ao redor

                    if (valor.equals("INSS:")) {
                        nfse.setValorInss(convertValueToDouble(content.get(i + 1).replace("INSS: R$", "").trim()));
                        break;
                    }

                    if (valoresRetencoes.length > 0 && valor.startsWith("PIS:")) {
                        nfse.setValorPis(convertValueToDouble(valoresRetencoes[2].trim()));
                    }

                    if (valoresRetencoes.length > 1 && valoresRetencoes[3].contains("COFINS:")) {
                        nfse.setValorCofins(convertValueToDouble(valoresRetencoes[5].trim()));
                    }

                    if (valoresRetencoes.length > 3 && valoresRetencoes[6].contains("IR:")) {
                        nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[8].trim()));
                    }

                    if (valoresRetencoes.length > 2 && valoresRetencoes[9].contains("CSLL:")) {
                        nfse.setValorCsll(convertValueToDouble(valoresRetencoes[11].trim()));
                    }

                    if (valoresRetencoes.length > 12 && valoresRetencoes[12].contains("INSS:")) {
                        nfse.setValorInss(convertValueToDouble(valoresRetencoes[14].trim()));
                    }
                }
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.BELO_HORIZONTE.getCityCode(),
                        AvailableCities.BELO_HORIZONTE.getName(),
                        AvailableCities.BELO_HORIZONTE.getUf(),
                        null));
    }
}
