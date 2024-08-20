package br.com.onebyone.auto4doc.messaging.handler;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum AvailableCities {
    LONDRINA("Londrina", "4113700", "41", new City4113700Handler()),
    ESTEIO("Esteio", "4307708", "43", new City4307708Handler()),
    SAO_PAULO("São Paulo", "3550308", "35", new SaoPauloHandler()),
    CAIEIRAS("Caieiras", "3509007", "35", new City3509007Handler()),
    CAMPINAS("Campinas", "3509502", "35", new CampinasHandler()),
    DIADEMA("Diadema", "3513801", "35", new City3513801Handler()),
    //DIADEMA("Diadema","3513801", "35", new PatternGinfesHandler()),
    SAO_BERNARDO_CAMPO("São Bernardo do Campo", "3548708", "35", new City3548708Handler()),
    SANTO_ANDRE("Santo Andre", "3547809", "35", new City3547809Handler()),
    CAMPO_GRANDE("Campo Grande", "5002704", "50", new City5002704Handler()),
    STA_RITA_SAPUCAI("Santa Rita do Sapucai", "3159605", "31", new City3159605Handler()),
    CONCEICAO_OUROS("Conceição dos Ouros", "3117801", "31", new City3117801Handler()),
    MANAUS("Manaus", "1302603", "13", new City1302603Handler()),
    ITAJUBA("Itajuba", "3132404", "31", new City3132404Handler()),
    LAVRAS("Lavras", "3138203", "31", new City3138203Handler()),
    CABO_SANTO_AGOSTINHO("Cabo de Santo Agostinho", "2602902", "26", new City2602902Handler()),
    CACHOEIRA_MINAS("Cachoeira de Minas", "3109709", "31", new City3109709Handler()),
    LORENA("Lorena", "3527207", "35", new City3527207Handler()),
    LAURO_FREITAS("Lauro de Freitas", "2919207", "29", new City2919207Handler()),
    DANFSE("DANFSe", "6100001", "61", new DANFSeHandler()),
    BARUERI("Barueri", "3505708", "SP", new City3505708Handler()),
    //SAO_CAETANO_SUL("São Caetano do Sul", "3548807", "SP", new PatternGinfesHandler());
    SAO_CAETANO_SUL("São Caetano do Sul", "3548807", "SP", new City3548807Handler()),
    DESCALVADO("Descalvado", "3513702", "SP", new City3513702Handler()),
    POUSO_ALEGRE("Pouso Alegre", "3152501", "MG", new City3152501Handler()),
    BELO_HORIZONTE("Belo Horizonte", "3106200", "MG", new City3106200Handler()),
    BOTUCATU("Botucatu", "3507506", "SP", new City3507506Handler()),
    COTIA("Cotia", "3513009", "SP", new City3513009Handler()),
    AMPACET("AMPACET", "9000001", "AR", new CityAmpacetHandler()),
    OVNIPLAST("OVNIPLAST", "9000002", "AR", new CityOvniplastHandler()),
    EMBU_ARTES("Embu das Artes", "3515004", "SP", new City3515004Handler()),
    GOIANIA("Goiânia", "5208707", "GO", new City5208707Handler()),
    JARINU("Jarinu", "3525201", "SP", new City3525201Handler()),
    PARAISOPOLIS("Paraisópolis", "3147303", "MG", new City3147303Handler()),
    PIRANGUINHO("Piranguinho", "3151008", "MG", new City3151008Handler()),
    SAO_JOSE_DOS_CAMPOS("São José dos Campos", "3549904", "SP", new City3549904Handler()),
    SAO_CARLOS("São Carlos", "3548906", "SP", new City3548906Handler()),
    JOINVILLE("Joinville", "4209102", "SC", new City4209102Handler()),
    RESENDE("Resende", "3304201", "RJ", new City3304201Handler()),
    RIBEIRAO_PRETO("Ribeirão Preto", "3543402", "SP", new City3543402Handler()),
    MAUA("Mauá", "3529401", "SP", new City3529401Handler()),
    CACAPAVA("Caçapava", "3508504", "SP", new City3508504Handler()),
    EXTREMA("Extrema", "3125101", "MG", new City3125101Handler()),
    INDAIATUBA("Indaiatuba", "3520509", "SP", new City3520509Handler()),
    RIBEIRAO_PIRES("Ribeirão Pires", "3543303", "SP", new City3543303Handler()),
    VARGINHA("Varginha", "3170701", "MG", new City3170701Handler()),
    NITEROI("Niteroi", "3303302", "RJ", new City3303302Handler()),
    FLORIANOPOLIS("Florianópolis", "4205407", "SC", new City4205407Handler()),
    ITAUNA("Itaúna", "3133808", "MG", new City3133808Handler()),
    CAMPESTRE("Campestre", "3111002", "MG", new City3111002Handler()),
    TAUBATE("Taubaté", "3554102", "SP", new City3554102Handler()),
    DANFPSE("danfpse", "4205407", "SC", new City4205407Handler()),
    CURITIBA("Curitiba", "4106902", "PR", new City4106902Handler()),
    ITUPEVA("Itupeva", "3524006", "SP", new City3524006Handler()),
    RIO_DE_JANEIRO("Rio de Janeiro", "3304557", "RJ", new City3304557Handler()),
    GUARULHOS("Guarulhos", "3518800", "SP", new City3518800Handler()),
    FORTALEZA("Fortaleza", "2304400", "CE", new City2304400Handler()),
    JANDIRA("Jandira", "3525003", "SP", new City3525003Handler()),
    SAO_LEOPOLDO("São Leopoldo", "4318705", "RS", new City4318705Handler()),
    JACAREI("Jacareí", "3524402", "SP", new City3524402Handler()),
    SANTOS("Santos", "3548500", "SP", new City3548500Handler()),
    COLOMBO("Colombo", "4105805", "PR", new City4105805Handler()),
    SOROCABA("Sorocaba", "3552205", "SP", new City3552205Handler()),
    PORTO_ALEGRE("Porto Alegre", "4314902", "RS", new City4314902Handler()),
    BELEM("Belém", "1501402", "PA", new City1501402Handler()),
    JOAO_PESSOA("João Pessoa", "2507507", "PB", new City2507507Handler()),
    PETROPOLIS("Petrópolis", "3303906", "RJ", new City3303906Handler()),
    SINOP("Sinop", "5107909", "MT", new City5107909Handler()),
    CAMPO_BOM("Campo Bom", "4303905", "RS", new City4303905Handler()),
    CASCAVEL("Cascavel", "4104808", "PR", new City4104808Handler()),
    VALINHOS("Valinhos", "3556206", "SP", new City3556206Handler()),
    CAJAMAR("Cajamar", "3509205", "SP", new City3509205Handler()),
    OSASCO("Osasco", "3534401", "SP", new City3534401Handler()),
    MACEIO("Maceió", "2704302", "AL", new City2704302Handler()),
    ARIQUEMES("Ariquemes", "1100023", "RO", new City1100023Handler()),
    RECIFE("Recife", "2611606", "PE", new City2611606Handler()),
    VILA_VELHA("Vila Velha", "3205200", "ES", new City3205200Handler()),
    CANOAS("Canoas", "4304606", "RS", new City4304606Handler()),
    PALMAS("Palmas", "1721000", "TO", new City1721000Handler()),
    SAO_JOSE("São José", "4216602", "SC", new City4216602Handler()),
    PINDAMONHANGABA("Pindamonhangaba", "3538006", "SP", new City3538006Handler()),
    ANAPOLIS("Anapolis", "5201108", "GO", new City5201108Handler()),
    ATIBAIA("Atibaia", "3504107", "SP", new City3504107Handler()),
    CUIABA("Cuiabá", "5103403", "MT", new City5103403Handler()),
    DISTRITO_FEDERAL("Distrito Federal", "5300108", "DF", new City5300108Handler()),
    FOZ_IGUACU("Foz do Iguaçu", "4108304", "PR", new City4108304Handler()),
    ASSIS("Assis", "3504008", "SP", new City3504008Handler()),
    CAMPO_LIMPO_PAULISTA("Campo Limpo Paulista", "3509601", "SP", new City3509601Handler()),
    ITU("Itu", "3523909", "SP", new City3523909Handler()),
    ALMIRANTE_TAMANDARE("Almirante Tamandaré", "4100400", "PR", new City4100400Handler()),
    ITAPECERICA_DA_SERRA("Itapecerica da Serra", "3522208", "SP", new City3522208Handler()),
    GUARATINGUETA("Guaratinguetá", "3518404", "SP", new City3518404Handler()),
    CACHOEIRINHA("Cachoeirinha", "4303103", "RS", new City4303103Handler()),
    CARUARU("Caruaru", "2604106", "PE", new City2604106Handler()),
    MONTEIRO_LOBATO("Monteiro Lobato", "3531704", "SP", new City3531704Handler()),
    MOSSORO("Mossoró", "2408003", "RN", new City2408003Handler()),
    PALHOCA("Palhoça", "4211900", "SC", new City4211900Handler()),
    NATAL("Natal", "2408102", "RN", new City2408102Handler()),
    PORTO_VELHO("Porto Velho", "1100205", "RO", new City1100205Handler()),
    ARROIO_DO_MEIO("Arroio do Meio", "4301008", "RS", new City4301008Handler()),
    JUNDIAI("Jundiaí", "3525904", "SP", new City3525904Handler()),
    SALVADOR("Salvador", "2927408", "BA", new City2927408Handler()),
    TERESINA("Teresina", "2211001", "PI", new City2211001Handler()),
    DUQUE_DE_CAXIAS("Duque de Caxias", "3301702", "RJ", new City3301702Handler()),
    PIRAPORA_BOM_JESUS("Pirapora do Bom Jesus", "3539103", "SP", new City3539103Handler()),
    SUMARE("Sumaré", "3552403", "SP", new City3552403Handler()),
    ITAPEVI("Itapevi", "3522505", "SP", new City3522505Handler()),
    MOGI_DAS_CRUZES("Mogi das Cruzes", "3530607", "SP", new City3530607Handler()),
    JAMBEIRO("Jambeiro", "3524907", "SP", new City3524907Handler()),
    PIRACICABA("Piracicaba", "3538709", "SP", new City3538709Handler()),
    UBERLANDIA("Uberlandia", "3170206", "MG", new City3170206Handler()),
    ITAJAI("Itajaí", "4208203", "SC", new City4208203Handler()),
    PIRAPOZINHO("Pirapozinho", "3539202", "SP", new City3539202Handler()),
    ARACAJU("Aracaju", "2800308", "SE", new City2800308Handler()),
    CORNELIO_PROCOPIO("Cornélio Procópio", "4106407", "PR", new City4106407Handler()),
    CAMPO_FORMOSO("Campo Formoso", "2906006", "BA", new City2906006Handler()),
    POCOS_DE_CALDAS("Poços de Caldas", "3151800", "MG", new City3151800Handler()),
    SAO_JOSE_DO_RIO_PRETO("São José do Rio Preto", "3549805", "SP", new City3549805Handler()),
    SAO_GONCALO("São Gonçalo", "3304904", "RJ", new City3304904Handler()),
    BLUMENAU("Blumenau", "4202404", "SC", new City4202404Handler()),
    ITAPOA("Itapoa", "4208450", "SC", new City4208450Handler()),
    VOLTA_REDONDA("Volta Redonda", "3306305", "RJ", new City3306305Handler()),
    TRES_LAGOAS("Três Lagoas", "5008305", "MS", new City5008305Handler()),
    CONGONHAL("Congonhal", "3117900", "MG", new City3117900Handler()),
    OLINDA("Olinda", "2609600", "PE", new City2609600Handler()),
    SUZANO("Suzano", "3552502", "SP", new City3552502Handler()),
    ARAGUAINA("Araguaína", "1702109", "TO", new City1702109Handler()),
    GARUVA("Garuva", "4205803", "SC", new City4205803Handler()),
    CARAPICUIBA("Carapicuíba", "3510609", "SP", new City3510609Handler()),
    ARUJA("Arujá", "3503901", "SP", new City3503901Handler()),
    TRINDADE("Trindade", "5221403", "GO", new City5221403Handler());


    private final String name;
    private final String cityCode;
    private final String uf;
    private final CityHandler cityHandler;

    AvailableCities(String name, String cityCode, String uf, CityHandler cityHandler) {
        this.name = name;
        this.cityCode = cityCode;
        this.uf = uf;
        this.cityHandler = cityHandler;
    }

    public static AvailableCities getCity(String name) {
        return Arrays
                .stream(AvailableCities.values())
                .filter(city -> ConvertValues.normalizeString(city.name).equals(name))
                .findFirst()
                .orElse(null);
    }
}
