package br.com.onebyone.rec4doc.messaging.nfse.handler;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.rec4doc.db.entity.MunicipioEntity;
import br.com.onebyone.rec4doc.db.entity.NFSeEntity;
import br.com.onebyone.rec4doc.db.entity.AgenteEntity;
import br.com.onebyone.rec4doc.messaging.nfse.dictionary.City3509007Dictionary;
import br.com.onebyone.rec4doc.messaging.model.OrdemCompra;
import br.com.onebyone.rec4doc.messaging.nfse.dictionary.City3509502Dictionary;
import br.com.onebyone.rec4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.rec4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.rec4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class City3509007Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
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

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.NUMERO_NOTA)) {
                String[] strings = content.get(i + 1).split("/");
                nfse.setNumeroNota(strings[0].replaceAll("[^0-9]", ""));
                nfse.setSerie(strings[1]);
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.CODIGO_VERIFICACAO)) {
                indexVisited.add(i);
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

            if (normalizedContent.startsWith(City3509007Dictionary.PRESTADOR_SERVICOS) && labelVisited.add(City3509007Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).startsWith(City3509007Dictionary.TOMADOR_SERVICOS))) {
                    String lineContent = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (lineContent.startsWith(City3509007Dictionary.RAZAO_SOCIAL))  {
                        prestador.setNome(content.get(line).substring(13).stripLeading());
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (normalizedContent.startsWith(City3509007Dictionary.TOMADOR_SERVICOS) && labelVisited.add(City3509007Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).startsWith(City3509007Dictionary.DISCRIMINACAO_SERVICOS))) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City3509007Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).substring(13).stripLeading());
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

            if (normalizedContent.startsWith(City3509007Dictionary.IBS) && labelVisited.add(City3509007Dictionary.IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (normalizedContent.startsWith(City3509007Dictionary.IBS_2) && labelVisited.add(City3509007Dictionary.IBS_2)) {
                String valorIbs = content.get(i + 7);
                if (convertValueToDouble(valorIbs) > 0) {
                    nfse.setValorIbs(convertValueToDouble(valorIbs));
                    indexVisited.add(i + 7);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3509007Dictionary.CBS) && labelVisited.add(City3509007Dictionary.CBS)) {
                nfse.setValorCbs(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3509007Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3509007Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (normalizedContent.startsWith(City3509007Dictionary.VALOR_SERVICO) && labelVisited.add(City3509007Dictionary.VALOR_SERVICO)) {
                String[] strings = normalizedContent.split("=");
                nfse.setValorServico(convertValueToDouble(strings[1]));
                nfse.setValorNota(convertValueToDouble(strings[1]));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.VALOR_TOTAL_DEDUCOES)) {
                try {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3509007Dictionary.SERVICO) && labelVisited.add(City3509007Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3509007Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3509007Dictionary.ISS_RETIDO)) {
                if (normalizedContent.equals("sim")) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CAIEIRAS.getCityCode(),
                        AvailableCities.CAIEIRAS.getName(),
                        AvailableCities.CAIEIRAS.getUf(),
                        null));
    }
}
