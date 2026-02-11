package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3534401Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3534401Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City3534401Dictionary.DATA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDate.parse(normalizedContent.split(": ")[1].replaceAll("^\\s+", ""), dateFormat).atStartOfDay());
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City3534401Dictionary.SERIE_NOTA)) {
                nfse.setSerie(content.get(i).split(": ")[1]);
                continue;
            }

            if (normalizedContent.startsWith(City3534401Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(normalizedContent.split(": ")[1]);
                nfse.setCancelada("N");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.RPS_NUMERO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.RPS_NUMERO)) {
                nfse.setRpsNumero(content.get(i + 1));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3534401Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3534401Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(": ")[1]);
                    }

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

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).startsWith(City3534401Dictionary.CODIGO_SERVICO))) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3534401Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(": ")[1]);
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

            if (normalizedContent.startsWith(City3534401Dictionary.CODIGO_SERVICO)) {
                String servico;
                int numberOfLines = i + 2;
                for (int line = i; line <= numberOfLines; line++) {
                    servico = getCodigoServico(content.get(line).replaceAll(",", "."));
                    if (servico != null) {
                        nfse.setServico(servico);
                        nfse.setServicoLC116(servico);
                        break;
                    }
                    indexVisited.add(line);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3534401Dictionary.CODIGO_SERVICO_2)) {
                String servico = getCodigoServico(normalizedContent.split("cod. servico")[1]);
                if (servico != null) {
                    nfse.setServico(servico);
                    nfse.setServicoLC116(servico);
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3534401Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3534401Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.IR)) {
                if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.INSS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.COFINS)) {
                if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.PIS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorCofins(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.CSLL)) {
                if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.OUTROS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorCsll(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.INSS)) {
                if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorInss(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.PIS)) {
                if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorPis(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3534401Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3534401Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido("S");
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.OSASCO.getCityCode(),
                        AvailableCities.OSASCO.getName(),
                        AvailableCities.OSASCO.getUf(),
                        null));
    }
}
