package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3109709Dictionary;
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
public class City3109709Handler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.NUMERO_NOTA, normalizedContent) >= THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i+1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String[] splitDate = content.get(i + 1).split(" ");
                    String date = splitDate[0] + " " + splitDate[2];
                    nfse.setDhEmissao(LocalDateTime.parse(date, dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 1;
                while (index < content.size()) {
                    if (content.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 10;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.CPF_CNPJ, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String documentValue = content.get(line + 5).replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.RAZAO_SOCIAL, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line  + 5));
                        if((TextSimilarityComparator.findSimilarity(City3109709Dictionary.LOGRADOURO, normalizeString(content.get(line + 5)))) > THRESHOLD_COMPARISON) {
                            prestador.setNome(content.get(line + 4));
                        }
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 7;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 4));
                        if((TextSimilarityComparator.findSimilarity(City3109709Dictionary.LOGRADOURO, normalizeString(content.get(line + 4)))) > THRESHOLD_COMPARISON) {
                            estabelecimento.setNome(content.get(line + 3));
                        }
                    } else if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.CPF_CNPJ_DOCUMENTO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String documentValue = content.get(line + 4).replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3109709Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while ((TextSimilarityComparator.findSimilarity(City3109709Dictionary.DESCRICAO_ISS, normalizeString(content.get(line)))) < THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.VALOR_TOTAL_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.VALOR_TOTAL_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3109709Dictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(City3109709Dictionary.VALOR_LIQUIDO_NOTA)) {
                String[] strings = normalizedContent.split(":");
                nfse.setValorNota(convertValueToDouble(strings[1]));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.RPS)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.SERVICO_LC116, normalizedContent.split(";")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.SERVICO_LC116)) {
                String codigoServico = content.get(i).split(";")[1];
                nfse.setServicoLC116(codigoServico);
                nfse.setServico(codigoServico);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3109709Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3109709Dictionary.ISS_RETIDO)) {
                String[] strings = content.get(i + 7).split(" ");
                if (strings[0].equals("1")) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 7);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CACHOEIRA_MINAS.getCityCode(),
                        AvailableCities.CACHOEIRA_MINAS.getName(),
                        AvailableCities.CACHOEIRA_MINAS.getUf(),
                        null));
    }
}
