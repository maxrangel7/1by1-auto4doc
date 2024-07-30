package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3117900Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4205803Dictionary;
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
public class City4205803Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        prestador.setNome(content.get(0));

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(City4205803Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City4205803Dictionary.CPF_CNPJ_PRESTADOR)) {
                String prestadorId = normalizedContent.split(":")[1].replaceAll("[^0-9]", "");
                prestador.setId(prestadorId);
                nfse.setPrestador(prestadorId);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    if (content.get(i + 1).equals("no")) {
                        String dataEmissao = content.get(i + 2) + ' ' + content.get(i + 3);
                        nfse.setDhEmissao(LocalDateTime.parse(dataEmissao, dateFormat));
                        indexVisited.add(i + 2);
                        indexVisited.add(i + 3);
                    } else {
                        String dataEmissao = content.get(i + 1) + ' ' + content.get(i + 2);
                        nfse.setDhEmissao(LocalDateTime.parse(dataEmissao, dateFormat));
                        indexVisited.add(i + 1);
                        indexVisited.add(i + 2);
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 21;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        if (content.get(line + 2).equals("de")) {
                            estabelecimento.setNome(content.get(line + 3));
                            indexVisited.add(line + 3);
                            continue;
                        }
                        if (content.get(line + 2).equals("do")) {
                            estabelecimento.setNome(content.get(line + 3));
                            indexVisited.add(line + 3);
                            continue;
                        }
                        estabelecimento.setNome(content.get(line + 2));
                        indexVisited.add(line + 2);
                    } else if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CPF_CNPJ_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        if (content.get(line + 1).equals("de")) {
                            String estabelecimentoId = content.get(line + 3).replaceAll("[^0-9]", "");
                            estabelecimento.setId(estabelecimentoId);
                            nfse.setEstabelecimento(estabelecimentoId);
                            indexVisited.add(line + 3);
                            continue;
                        }
                        if (content.get(line + 1).equals("do")) {
                            String estabelecimentoId = content.get(line + 3).replaceAll("[^0-9]", "");
                            estabelecimento.setId(estabelecimentoId);
                            nfse.setEstabelecimento(estabelecimentoId);
                            indexVisited.add(line + 3);
                            continue;
                        }
                        String estabelecimentoId = content.get(line + 2).replaceAll("[^0-9]", "");
                        estabelecimento.setId(estabelecimentoId);
                        nfse.setEstabelecimento(estabelecimentoId);
                        indexVisited.add(line + 2);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CODIGO_SERVICO)) {
                nfse.setServico(content.get(i + 8));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.ALIQUOTA_ISS)) {
                String aliquota = content.get(i + 8);
                aliquota = aliquota.substring(0, 6);
                nfse.setAliqIss(convertValueToDouble(aliquota, 4));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).contains(City4205803Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.VALOR_TOTAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.VALOR_TOTAL)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205803Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205803Dictionary.CODIGO_SERVICO_LC_116)) {
                nfse.setServicoLC116(content.get(i + 1).replaceAll("[^0-9]", ""));
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.GARUVA.getCityCode(),
                        AvailableCities.GARUVA.getName(),
                        AvailableCities.GARUVA.getUf(),
                        null));
    }
}
