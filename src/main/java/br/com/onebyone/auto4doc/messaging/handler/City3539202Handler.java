package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3539202Dictionary;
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
public class City3539202Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3539202Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 6));
                        indexVisited.add(line + 6);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3539202Dictionary.DISCRIMINACAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        int index = 4;
                        if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.LOGRADOURO, normalizeString(content.get(line + 4))) > THRESHOLD_COMPARISON) {
                            index = 3;
                        }
                        estabelecimento.setNome(content.get(line + index));
                        indexVisited.add(line + index);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3539202Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3539202Dictionary.ISS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null) {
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

            if ((TextSimilarityComparator.findSimilarity(City3539202Dictionary.INFORMACOES_COMPLEMENTARES, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.INFORMACOES_COMPLEMENTARES)) {
                int line = i + 1;
                while (line < content.size()) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null) {
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }
                    indexVisited.add(line);
                    line++;
                }
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.VALOR_TOTAL_NOTA) && labelVisited.add(City3539202Dictionary.VALOR_TOTAL_NOTA)) {
                String[] lineContent = content.get(i + 7).split(" ");
                nfse.setValorServico(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(City3539202Dictionary.VALOR_LIQUIDO_NOTA)) {
                String[] lineContent = normalizedContent.split(" ");
                nfse.setValorNota(convertValueToDouble(lineContent[lineContent.length - 1]));
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.PIS) && labelVisited.add(City3539202Dictionary.PIS)) {
                String[] lineContent = content.get(i + 8).split(" ");
                nfse.setValorPis(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 8);
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.COFINS) && labelVisited.add(City3539202Dictionary.COFINS)) {
                String[] lineContent = content.get(i + 7).split(" ");
                nfse.setValorCofins(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.INSS) && labelVisited.add(City3539202Dictionary.INSS)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorInss(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.IR) && labelVisited.add(City3539202Dictionary.IR)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorIrrf(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.CSLL) && labelVisited.add(City3539202Dictionary.CSLL)) {
                String[] lineContent = content.get(i + 6).split(" ");
                nfse.setValorCsll(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.VALOR_TOTAL_DEDUCOES)) {
                String[] lineContent = content.get(i + 7).split(" ");
                nfse.setValorDeducao(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6).replace("%", ""), 2));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.VALOR_ISS)) {
                String[] lineContent = content.get(i + 7).split(" ");
                nfse.setValorIss(convertValueToDouble(lineContent[lineContent.length - 1]));
                indexVisited.add(i + 7);
            }

            if (normalizedContent.contains(City3539202Dictionary.LC116) && labelVisited.add(City3539202Dictionary.LC116)) {
                String codigoServico = getCodigoServico(normalizedContent.split(":")[1]);
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539202Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539202Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 6));
                if (content.get(i + 5).contains("%")){
                    nfse.setServico(codigoServico);
                } else {
                    codigoServico = getCodigoServico(content.get(i + 5));
                    nfse.setServico(codigoServico);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3539202Dictionary.ISS_RETIDO) && labelVisited.add(City3539202Dictionary.ISS_RETIDO)) {
                if (content.get(i + 7).split(" ")[1].equalsIgnoreCase("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.PIRAPOZINHO.getCityCode(),
                        AvailableCities.PIRAPOZINHO.getName(),
                        AvailableCities.PIRAPOZINHO.getUf(),
                        null));
    }

}
