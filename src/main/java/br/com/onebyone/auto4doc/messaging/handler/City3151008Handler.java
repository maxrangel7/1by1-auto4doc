package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City1302603Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151008Dictionary;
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
public class City3151008Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("S");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City1302603Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1302603Dictionary.NUMERO_NOTA)) {
                int index = i + 4;
                String numero = null;
                nfse.setNumeroNota(numero);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 4;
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

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 4), dateFormat));
                    indexVisited.add(i + 4);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 15;
                for (int line = i + 4; line <= numberOfLines; line++) {
                    String[] document = content.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.CPF_CNPJ, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        String id = content.get(line + 1).replaceAll("[^0-9]", "");
                        prestador.setId(id);
                        nfse.setPrestador(id);
                        indexVisited.add(line + 1);
                    } else if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.RAZAO_SOCIAL, normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 16;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.RAZAO_SOCIAL, lineContent) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                    } else if (lineContent.contains(City3151008Dictionary.CPF_CNPJ)) {
                        String id = content.get(line + 1).replaceAll("[^0-9]", "");
                        estabelecimento.setId(id);
                        nfse.setEstabelecimento(id);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3151008Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                // while (!(normalizeString(content.get(line)).contains(City3151008Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
                    // Get ordem compra
                    // OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                //    if (ordemCompra != null){
                //        nfse.setOrdemServico(ordemCompra.getNumero());
                //        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                //    }

                //    discriminacao.append(content.get(line));
                //    discriminacao.append("\n");
                //    indexVisited.add(line);
                //     line++;
                // }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            // if (normalizedContent.contains(City3106200Dictionary.VALOR_LIQUIDO_NOTA)) {
            //    String[] strings = normalizedContent.split(" = ");
            //    nfse.setValorNota(convertValueToDouble(strings[1]));
            //    continue;
            // }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6),4));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido("N");
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.SERVICO)) {
                nfse.setServico(content.get(i + 1).split(" - ")[0]);
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3151008Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3151008Dictionary.SERVICO)) {
                nfse.setServico(content.get(i + 1).split(" - ")[0]);
                indexVisited.add(i + 1);
            }
        }

        if (isInvoice) nfse.setValorNota(nfse.getValorServico());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.PIRANGUINHO.getCityCode(),
                        AvailableCities.PIRANGUINHO.getName(),
                        AvailableCities.PIRANGUINHO.getUf(),
                        null));
    }
}
