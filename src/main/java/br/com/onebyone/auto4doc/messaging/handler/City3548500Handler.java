package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3548500Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.*;

@Slf4j
public class City3548500Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();


        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.DATA_HORA_EMISSAO)) {
                DateValidatorUsingDateTimeFormatter validatorUsingDateTimeFormatter =
                        new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line < i + 3; line++) {
                    String stringDataHoraEmissao = normalizeString(content.get(line));
                    if (validatorUsingDateTimeFormatter.isValid(stringDataHoraEmissao)) {
                        nfse.setDhEmissao(LocalDateTime.parse(stringDataHoraEmissao, dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 2;
                while (index < content.size()) {
                    if (content.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.RPS_NUMERO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.RPS_NUMERO)) {
                if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 4));
                indexVisited.add(i + 4);
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 18;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (normalizeString(content.get(line)).startsWith(City3548500Dictionary.RAZAO_SOCIAL)) {
                        String[] s = content.get(line).split(":");
                        if (s.length > 1) {
                            prestador.setNome(s[1].stripLeading());
                            indexVisited.add(line);
                        } else {
                            prestador.setNome(content.get(line + 1));
                            indexVisited.add(line + 1);
                        }
                    } else if (normalizeString(content.get(line)).startsWith(City3548500Dictionary.CPF_CNPJ)) {
                        for (int lineCpfCnpj = i ; lineCpfCnpj < i + 3; lineCpfCnpj++) {
                            String cpfCnpj = getCnpj(content.get(lineCpfCnpj));
                            if (cpfCnpj != null) {
                                prestador.setId(cpfCnpj);
                                nfse.setPrestador(cpfCnpj);
                                indexVisited.add(lineCpfCnpj);
                                break;
                            }
                        }
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 18;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (normalizeString(content.get(line)).startsWith(City3548500Dictionary.RAZAO_SOCIAL)) {
                        String[] s = content.get(line).split(":");
                        if (s.length > 1) {
                            estabelecimento.setNome(s[1].stripLeading());
                            indexVisited.add(line);
                        } else {
                            estabelecimento.setNome(content.get(line + 1));
                            indexVisited.add(line + 1);
                        }
                    } else if (normalizeString(content.get(line)).startsWith(City3548500Dictionary.CPF_CNPJ)) {
                        for (int lineCpfCnpj = i ; lineCpfCnpj < i + 3; lineCpfCnpj++) {
                            String cpfCnpj = getCnpj(content.get(lineCpfCnpj));
                            if (cpfCnpj != null) {
                                estabelecimento.setId(cpfCnpj);
                                nfse.setEstabelecimento(cpfCnpj);
                                indexVisited.add(lineCpfCnpj);
                                break;
                            }
                        }
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3548500Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.CODIGO_SERVICO)) {
                String[] codigoServico = content.get(i + 1).split("/");
                nfse.setServico(getCodigoServico(codigoServico[1]));
                nfse.setServicoLC116(getCodigoServico(codigoServico[0]));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.ISS_RETIDO)) {
                if (normalizeString(content.get(i + 1)).contains("(x) sim")) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3548500Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3548500Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SANTOS.getCityCode(),
                        AvailableCities.SANTOS.getName(),
                        AvailableCities.SANTOS.getUf(),
                        null));
    }
}
