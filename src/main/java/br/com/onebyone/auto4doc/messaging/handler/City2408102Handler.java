package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City2408102Dictionary;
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
public class City2408102Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City2408102Dictionary.DATA_HORA_EMISSAO)) {
                String dataHoraString = normalizedContent.split(": ")[1].replace("as", "");
                dataHoraString = dataHoraString.replaceAll("\\s+", " ");
                nfse.setDhEmissao(LocalDateTime.parse(dataHoraString, dateFormat));
                continue;
            }

            if (normalizedContent.startsWith(City2408102Dictionary.CODIGO_VERIFICACAO)) {
                String[] codigo = normalizedContent.split(":");
                if (codigo.length > 1) {
                    nfse.setCodigoVerificacao(codigo[1].trim());
                } else {
                    nfse.setCodigoVerificacao(content.get(i + 1));
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2408102Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City2408102Dictionary.RAZAO_SOCIAL_PRESTADOR)) {
                        String[] razaoSocial = content.get(line).split(":");
                        if (razaoSocial.length > 1) {
                            prestador.setNome(razaoSocial[1].trim());
                        } else {
                            prestador.setNome(content.get(line + 1));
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

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2408102Dictionary.CODIGO_SERVICO, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City2408102Dictionary.RAZAO_SOCIAL_TOMADOR)) {
                        String[] razaoSocial = content.get(line).split(":");
                        if (razaoSocial.length > 1) {
                            estabelecimento.setNome(razaoSocial[1].trim());
                        } else {
                            estabelecimento.setNome(content.get(line + 1));
                        }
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

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).contains(City2408102Dictionary.VALOR_TOTAL_NOTA))) {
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

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.VALOR_TOTAL_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.VALOR_TOTAL_DEDUCOES)) {
                if (content.get(i + 5).equals("*,**")) continue;
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.ALIQUOTA_ISS)) {
                if (content.get(i + 5).equals("*,**")) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 10);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.VALOR_ISS)) {
                if (content.get(i + 5).equals("*,**")) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.INSS)) {
                if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.IRRF)) {
                if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.CSLL)) {
                if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.COFINS)) {
                if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2408102Dictionary.PIS)) {
                if (TextSimilarityComparator.findSimilarity(City2408102Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.NATAL.getCityCode(),
                        AvailableCities.NATAL.getName(),
                        AvailableCities.NATAL.getUf(),
                        null));
    }
}
