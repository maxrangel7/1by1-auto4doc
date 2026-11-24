package br.com.onebyone.rec4doc.messaging.nfse.handler;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.rec4doc.db.entity.MunicipioEntity;
import br.com.onebyone.rec4doc.db.entity.NFSeEntity;
import br.com.onebyone.rec4doc.db.entity.AgenteEntity;
import br.com.onebyone.rec4doc.messaging.nfse.dictionary.City1702109Dictionary;
import br.com.onebyone.rec4doc.messaging.model.ConvertValues;
import br.com.onebyone.rec4doc.messaging.model.OrdemCompra;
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
public class City1702109Handler implements CityHandler{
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

            if (normalizedContent.startsWith(City1702109Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City1702109Dictionary.NUMERO_NOTA)) {
                int line = i + 1;
                String numeroNota = normalizedContent.split(": ")[1];
                while (!(normalizeString(content.get(line)).startsWith(City1702109Dictionary.CODIGO_VERIFICACAO))) {
                    if (content.get(line).matches("\\d+")) {
                        String numero = numeroNota + content.get(line);
                        nfse.setNumeroNota(numero);
                        nfse.setCancelada("N");
                        break;
                    }
                    line++;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.CODIGO_VERIFICACAO)) {
                if (content.get(i + 2).contains("Email")) {
                    nfse.setCodigoVerificacao(content.get(i + 3));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.DATA_HORA_EMISSAO)) {
                nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 3), dateFormat));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1702109Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.RAZAO_SOCIAL_PRESTADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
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

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1702109Dictionary.CODIGO_SERVICO, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
                        indexVisited.add(line + 1);
                    }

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

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City1702109Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City1702109Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1702109Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1702109Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.contains(City1702109Dictionary.ISS_RETIDO) && labelVisited.add(City1702109Dictionary.ISS_RETIDO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 2)));
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 2));
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                String valorIssRetido = content.get(i + 8);
                if ("*****".equals(valorIssRetido)) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.contains(City1702109Dictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(City1702109Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 4)));
                nfse.setValorCbs(convertValueToDouble(content.get(i + 5)));
                if (content.get(i + 6).split(" ").length > 1) {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 6).split(" ")[1]));
                } else {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 6)));
                }

            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ARAGUAINA.getCityCode(),
                        AvailableCities.ARAGUAINA.getName(),
                        AvailableCities.ARAGUAINA.getUf(),
                        null));
    }
}
