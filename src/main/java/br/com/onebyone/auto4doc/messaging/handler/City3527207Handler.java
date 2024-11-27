package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3527207Dictionary;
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
public class City3527207Handler implements CityHandler {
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

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.SERIE_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.SERIE_NOTA)) {
                nfse.setSerie(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;

            }
            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3527207Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3527207Dictionary.SERVICO, normalizedContent) < THRESHOLD_COMPARISON) {
                    String[] document = content.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(document[0])) > THRESHOLD_COMPARISON) {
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

            if ((normalizedContent.startsWith(City3527207Dictionary.DISCRIMINACAO_SERVICOS)) && labelVisited.add(City3527207Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3527207Dictionary.VALOR_SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.VALOR_SERVICO, normalizedContent.split(" = r\\$ ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.VALOR_SERVICO)) {
                String[] splitContent = content.get(i + 6).split(" = \\$ ");
                nfse.setValorServico(convertValueToDouble(splitContent[splitContent.length - 1]));
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent.split(" = r\\$ ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.VALOR_LIQUIDO_NOTA)) {
                String splitContent = normalizedContent.split(" = ")[1];
                nfse.setValorNota(convertValueToDouble(splitContent));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.PIS)) {
                String[] splitContent = content.get(i + 6).split(" = \\$ ");
                nfse.setValorPis(convertValueToDouble(splitContent[splitContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.COFINS)) {
                String[] splitContent = content.get(i + 6).split(" = \\$ ");
                nfse.setValorCofins(convertValueToDouble(splitContent[splitContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.INSS)) {
                String[] splitContent = content.get(i + 6).split(" = \\$ ");
                nfse.setValorInss(convertValueToDouble(splitContent[splitContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.IR)) {
                String[] splitContent = content.get(i + 6).split(" = \\$ ");
                nfse.setValorIrrf(convertValueToDouble(splitContent[splitContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.CSLL)) {
                String[] splitContent = content.get(i + 6).split(" = \\$ ");
                nfse.setValorCsll(convertValueToDouble(splitContent[splitContent.length - 1]));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.VALOR_TOTAL_DEDUCOES)) {
                String[] splitContent = content.get(i + 6).split(" = \\$ ");
                nfse.setValorDeducao(convertValueToDouble(splitContent[splitContent.length - 1]));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3527207Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3527207Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3527207Dictionary.SERVICO_LC116) && labelVisited.add(City3527207Dictionary.SERVICO_LC116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.LORENA.getCityCode(),
                        AvailableCities.LORENA.getName(),
                        AvailableCities.LORENA.getUf(),
                        null));
    }
}
