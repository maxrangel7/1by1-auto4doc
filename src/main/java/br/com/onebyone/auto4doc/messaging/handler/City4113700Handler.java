package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4113700Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.SaoPauloDictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4113700Handler implements CityHandler{
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.DATA_HORA_EMISSAO)) {
                int index = i + 1;
                try {
                    LocalDate localDate = LocalDate.parse(content.get(index), dateFormat);
                    nfse.setDhEmissao(localDate.atTime(00,00));
                    indexVisited.add(index);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4113700Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4113700Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String[] document = content.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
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

            if ((TextSimilarityComparator.findSimilarity(City4113700Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith("retencao"))) {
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

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.VALOR_TOTAL_NOTA, normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i).split("=")[1]));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.PIS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i).split(":")[1]));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.COFINS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i).split(":")[1]));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.INSS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i).split(":")[1]));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.IR, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i).split(":")[1]));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.CSLL, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i).split(":")[1]));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.VALOR_TOTAL_DEDUCOES)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.ALIQUOTA_ISSQN)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.VALOR_ISS)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.RPS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.RPS)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.SERVICO, normalizedContent.split(":")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City4113700Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4113700Dictionary.CANCELADA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CANCELADA)) {
                int index = i + 1;
                while (index < content.size()) {
                    try {
                        LocalDateTime dtCancelamento =  LocalDateTime.parse(content.get(index), dateFormat);
                        nfse.setCancelada("S");
                        indexVisited.add(index);
                        break;
                    } catch (Exception e) {
                        log.error(e.getMessage());
                        nfse.setCancelada("N");
                        indexVisited.add(index);
                    }
                    index++;
                }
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
                        AvailableCities.LONDRINA.getCityCode(),
                        AvailableCities.LONDRINA.getName(),
                        AvailableCities.LONDRINA.getUf(),
                        null));
    }
}
