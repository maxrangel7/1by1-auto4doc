package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3138203Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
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
public class City3138203Handler implements CityHandler {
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

            if (normalizedContent.contains(City3138203Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.NUMERO_NOTA)) {
                int index = 0;
                String[] output = content.get(index).split("/");
                nfse.setNumeroNota(output[0]);
                nfse.setSerie(output[1]);
                indexVisited.add(index);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.DATA_HORA_EMISSAO)) {
                int index = i + 1;
                while (index < content.size()) {
                    try {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(index), dateFormat));
                        indexVisited.add(index);
                        break;
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.CODIGO_VERIFICACAO)) {
                indexVisited.add(i);
                String[] codigoVerificacao = content.get(i + 1).split(" ");
                nfse.setCodigoVerificacao(codigoVerificacao[0]);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3138203Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String[] document = content.get(line).split(": ");

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        prestador.setNome(document[1]);
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3138203Dictionary.SERVICO, normalizedContent) < THRESHOLD_COMPARISON) {
                    String[] document = content.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(document[1]);
                    }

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

            if ((TextSimilarityComparator.findSimilarity(City3138203Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);
                nfse.setDescricao(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.VALOR_TOTAL_NOTA, normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.PIS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.COFINS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.INSS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.IR, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.CSLL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.VALOR_TOTAL_DEDUCOES)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.ALIQUOTA_ISSQN)) {
                indexVisited.add(i);
                String[] aliqIss = content.get(i + 5).split(" ");
                nfse.setAliqIss(convertValueToDouble(aliqIss[0]));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.ISS_RETIDO)) {
                indexVisited.add(i);
                nfse.setIssRetido(content.get(i + 1).equals("Sim") ? "S" : "N");
                indexVisited.add(i + 1);
            }


            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }


            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.RPS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.RPS)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.SERVICO, normalizedContent.split(":")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3138203Dictionary.OUTRAS_INFORMACOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3138203Dictionary.OUTRAS_INFORMACOES)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3138203Dictionary.OUTRAS_INFORMACOES_LIMITE, normalizeString(content.get(line)).split(" = ")[0]) > THRESHOLD_COMPARISON)) {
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
            }

        }

        if (isInvoice) {
            nfse.setValorNota(nfse.getValorServico());
            nfse.setDhUltimaAlteracaoPrestador(nfse.getDhRecepcao());
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.LAVRAS.getCityCode(),
                        AvailableCities.LAVRAS.getName(),
                        AvailableCities.LAVRAS.getUf(),
                        null));
    }
}
