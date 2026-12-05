# CEUB Finder --- Especificação de evolução e implementação

## 1. Objetivo

Evoluir o aplicativo Android CEUB Finder, preservando sua identidade
visual, funcionalidades existentes e arquitetura sempre que possível.

O aplicativo organiza o cadastro e a consulta de objetos encontrados no
ambiente do CEUB. A evolução prioritária é reduzir o trabalho manual do
funcionário responsável pelo cadastro: ele fotografa o objeto e recebe
uma sugestão automática de preenchimento, revisa os dados e informa
manualmente onde o objeto foi encontrado.

**Resultado esperado:** um fluxo de cadastro assistido por IA, integrado
ao banco SQLite já existente, sem remover ou regredir as funcionalidades
atuais.

## 2. Regras de implementação

1.  Antes de alterar arquivos, inspecionar o projeto completo e entender
    os fluxos existentes.
2.  Preservar funcionalidades, identidade visual, componentes Compose e
    regras de negócio já implementadas.
3.  Evitar reescritas desnecessárias. Reutilizar os Composables e
    utilitários existentes.
4.  Não substituir SQLiteOpenHelper por Room, Firebase ou banco remoto.
5.  Não introduzir backend, APIs em nuvem, chaves de API ou serviços
    externos para análise de imagem.
6.  O processamento de IA deve ocorrer localmente no dispositivo.
    Downloads iniciais de modelos podem exigir conexão, mas a inferência
    não deve enviar a imagem a um serviço remoto.
7.  Não salvar automaticamente os dados gerados pela IA. Toda sugestão
    deve ser apresentada em formulário editável e confirmada pelo
    funcionário.
8.  Não inventar atributos que não possam ser inferidos visualmente.
    Quando houver incerteza, usar campos vazios ou indicar "não
    identificado".
9.  Não alterar o schema do banco sem necessidade demonstrada. Se uma
    alteração for indispensável, implementar migração SQLite segura,
    incrementando `DATABASE_VERSION` e preservando os dados.
10. Fazer alterações pequenas, compiláveis e verificáveis. Não deixar
    código fictício, TODOs essenciais ou telas sem ação funcional.

## 3. Diagnóstico da base recebida

### Stack e configuração atuais

-   Kotlin.
-   Jetpack Compose e Material 3.
-   Navigation Compose.
-   SQLite puro por meio de `SQLiteOpenHelper`.
-   Coil para carregamento de imagens.
-   Android Photo Picker.
-   `minSdk = 26`.
-   `compileSdk = 37`.
-   `targetSdk = 37`.
-   Android Gradle Plugin 9.3.0.
-   Kotlin 2.2.10.
-   Gradle 9.6.0.

### Arquivos principais identificados

-   `app/src/main/AndroidManifest.xml`
-   `app/src/main/java/com/example/ceubfinder/MainActivity.kt`
-   `data/database/CeubDatabaseHelper.kt`
-   `data/model/Categoria.kt`
-   `data/model/Objeto.kt`
-   `ui/screens/admin/AdminScreens.kt`
-   `ui/screens/publico/PublicScreens.kt`
-   `ui/components/UiComponents.kt`
-   `util/FileUtils.kt`
-   `app/build.gradle.kts`
-   `gradle/libs.versions.toml`

### Banco existente

O banco `ceub_finder.db` contém:

**Tabela `categorias`** - `id`: PK autoincrementável. - `nome`: texto
único e obrigatório.

**Tabela `objetos`** - `id`: PK autoincrementável. - `categoria_id`: FK
para `categorias.id`. - `nome`. - `descricao`. - `local_especifico`. -
`ponto_referencia`. - `detalhes_local`. - `data_encontrado`. -
`data_cadastro`. - `foto_path`. - `status`. - `data_devolucao`.

Já existem operações de cadastro, consulta, edição, exclusão, alteração
de status e consultas com `INNER JOIN`. As categorias iniciais incluem
Eletrônicos, Carteiras e acessórios, Chaves, Materiais acadêmicos,
Vestuário, Garrafas e Outros.

**Diretriz:** aproveitar esses campos. A IA deve preencher `nome`,
`descricao` e sugerir `categoria_id`. A localização do achado, a data em
que foi encontrado e demais informações operacionais continuam sob
responsabilidade do funcionário.

### Navegação atual

O projeto possui uma única `MainActivity` e destinos internos do
Navigation Compose para início, busca, detalhes, informações, login
administrativo, dashboard, cadastro, gerenciamento e histórico.

A estrutura atual do Manifest registra somente `MainActivity`.

## 4. Funcionalidade principal: cadastro inteligente por fotografia

### 4.1 Fluxo esperado

1.  O funcionário acessa a área administrativa.
2.  Inicia um novo cadastro.
3.  Escolhe a opção **Cadastrar com IA**.
4.  O aplicativo abre a câmera e permite fotografar o objeto encontrado.
5.  A fotografia é armazenada no diretório interno do aplicativo.
6.  A imagem é processada por um modelo de IA on-device.
7.  O aplicativo recebe sugestões estruturadas.
8.  As sugestões são apresentadas no formulário de cadastro.
9.  O funcionário revisa, corrige e complementa os campos,
    principalmente o local onde o objeto foi encontrado.
10. O funcionário confirma o cadastro.
11. O registro e o caminho da fotografia são persistidos no SQLite
    usando o fluxo existente.

A análise não deve criar ou salvar um objeto no banco antes da
confirmação explícita do funcionário.

### 4.2 Campos sugeridos pela IA

A resposta da análise deve alimentar, quando possível:

  -----------------------------------------------------------------------
  Campo                               Comportamento
  ----------------------------------- -----------------------------------
  Nome do objeto                      Sugerir um nome curto e específico

  Descrição                           Gerar descrição objetiva das
                                      características visíveis

  Categoria                           Sugerir uma das categorias
                                      existentes no SQLite

  Cor predominante                    Identificar apenas quando
                                      visualmente clara

  Tipo/material aparente              Sugerir somente quando houver
                                      evidência visual

  Marca                               Preencher apenas se o logotipo ou
                                      nome estiver legível

  Modelo                              Preencher apenas quando houver
                                      identificação visual confiável

  Características adicionais          Listar detalhes visuais úteis para
                                      distinguir o objeto

  Local encontrado                    Não inferir; preenchimento manual

  Ponto de referência/detalhes do     Não inferir; preenchimento manual
  local                               

  Data em que foi encontrado          Não inferir; preenchimento pelo
                                      funcionário
  -----------------------------------------------------------------------

Os atributos auxiliares podem ser incorporados à descrição existente.
Não criar novas colunas apenas para armazenar cor, material, marca ou
modelo, a menos que exista justificativa funcional clara.

### 4.3 Qualidade e segurança dos dados gerados

-   Tratar a resposta do modelo como sugestão, nunca como verdade
    confirmada.
-   Não inferir dados pessoais, propriedade, identidade do dono ou
    conteúdo não visível.
-   Não afirmar marca, modelo ou material quando não houver evidência.
-   Não inventar números de série, valores, datas ou locais.
-   Permitir que o funcionário apague ou edite qualquer sugestão.
-   Se a análise falhar, manter a fotografia e permitir cadastro manual.
-   Exibir estado de processamento, sucesso e erro de forma clara.
-   Evitar bloquear a interface durante inferência ou tradução.
-   Não registrar imagens ou dados pessoais em logs.

## 5. Estratégia de IA on-device

### 5.1 Abordagem preferencial

Avaliar a API **ML Kit GenAI Direct Model Access
(`com.google.mlkit:genai-prompt`)**, que permite enviar entradas
multimodais (imagem e texto) ao Gemini Nano no dispositivo e definir
instruções específicas para análise visual.

A abordagem é preferível à API simples de Image Description porque o
produto precisa de mais do que uma frase: precisa de campos separados
para nome, descrição, categoria e características.

A solicitação ao modelo deve orientar a análise para objetos perdidos e
encontrados e pedir uma resposta estruturada. Exemplo conceitual de
instrução:

> Analise a fotografia de um objeto encontrado. Identifique somente
> características visíveis. Gere um nome curto, uma descrição objetiva,
> uma categoria escolhida exclusivamente da lista fornecida, cor
> predominante e características visuais. Informe marca ou modelo
> somente se forem claramente legíveis ou identificáveis. Não deduza
> onde o objeto foi encontrado, quem é seu proprietário ou informações
> que não estejam visíveis. Se não souber um campo, retorne vazio ou
> "não identificado".

A lista de categorias deve ser obtida do SQLite e fornecida ao modelo
como opções permitidas. A categoria retornada precisa ser validada e
associada ao ID real da tabela `categorias`; nunca inserir uma categoria
arbitrária gerada pelo modelo.

### 5.2 Resposta estruturada

Preferir saída tipada/estruturada quando suportada pela versão da API e
pelo dispositivo. Caso seja necessário solicitar JSON textual, validar e
desserializar com segurança; não confiar cegamente na resposta do
modelo.

Formato lógico esperado:

``` json
{
  "name": "Fone de ouvido sem fio preto",
  "description": "Fone de ouvido preto com arco ajustável e almofadas acolchoadas.",
  "category": "Eletrônicos",
  "color": "Preto",
  "material": "",
  "brand": "",
  "model": "",
  "visual_features": [
    "Arco ajustável",
    "Almofadas acolchoadas",
    "Sem fio aparente"
  ]
}
```

Os valores acima são apenas exemplo de formato, não dados fixos.

### 5.3 Idioma

A interface e os dados apresentados ao funcionário devem estar em
português do Brasil.

Priorizar resposta diretamente em português quando a capacidade do
modelo permitir. Se a resposta vier em inglês, utilizar a API de
tradução on-device do ML Kit (inglês → português), após verificar e
baixar o modelo de idioma necessário.

A tradução também deve ocorrer no dispositivo. Não enviar imagem ou
descrição a tradutor remoto.

### 5.4 Compatibilidade e fallback obrigatório

As APIs GenAI do ML Kit dependem do Gemini Nano/AICore e não estão
disponíveis em todos os aparelhos. Antes de exibir a ação de análise,
consultar o status de disponibilidade do recurso no dispositivo.

Implementar os seguintes estados:

-   **Disponível:** permitir análise.
-   **Preparando modelo:** explicar que o modelo precisa ser
    disponibilizado/baixado.
-   **Indisponível no aparelho:** informar claramente e oferecer
    cadastro manual.
-   **Falha na inferência:** manter a fotografia e oferecer nova
    tentativa ou cadastro manual.
-   **Falha na tradução:** não perder os dados; permitir revisão do
    texto original e edição manual.

Não presumir que um emulador ou qualquer celular Android seja compatível
com Gemini Nano. Validar em dispositivo físico compatível antes de
considerar a funcionalidade concluída.

### 5.5 Alternativa técnica

Se Direct Model Access não puder ser executada no dispositivo de teste,
avaliar a API ML Kit GenAI Image Description como alternativa
simplificada. Ela gera uma descrição curta, mas não deve ser tratada
como equivalente à resposta estruturada completa.

Se nenhuma API GenAI compatível estiver disponível, manter o fluxo
manual funcional e documentar a limitação técnica. Não substituir por
uma chamada de nuvem.

## 6. Reconhecimento de texto como recurso complementar

O fluxo principal deve ser a análise visual do objeto, não a leitura de
etiquetas.

Quando houver texto visível em embalagens, etiquetas, cartões ou
inscrições, oferecer reconhecimento de texto com ML Kit Text Recognition
como recurso complementar. O texto extraído pode ser apresentado em um
campo adicional de observações para revisão do funcionário.

-   O OCR não deve ser requisito para que o cadastro inteligente
    funcione.
-   Não presumir que todo objeto tenha etiqueta ou texto.
-   Tratar ausência de texto como resultado normal, não como erro.
-   Não usar o OCR para inventar nome, marca ou modelo.
-   Manter o resultado editável e sujeito à confirmação.

## 7. Captura e armazenamento da fotografia

-   Substituir ou complementar o fluxo atual do Photo Picker com captura
    real pela câmera.
-   Preferir integração Android nativa compatível com a configuração
    existente, utilizando `ActivityResultContracts.TakePicture` e
    `FileProvider`, ou CameraX se houver justificativa técnica.
-   Armazenar a imagem no armazenamento interno, reutilizando e
    aprimorando `FileUtils.kt`.
-   Persistir no SQLite somente o caminho local da imagem por meio de
    `foto_path`.
-   Tratar cancelamento, falha de captura, arquivo inexistente e falta
    de espaço.
-   Exibir prévia da imagem antes da análise e no formulário.
-   Evitar duplicar arquivos desnecessariamente ao refazer a análise.
-   Não exigir permissões amplas de armazenamento.

## 8. Estrutura de Activities e navegação

O aplicativo deve possuir pelo menos cinco Activities funcionais,
registradas no `AndroidManifest.xml`, com navegação por Intents
explícitos, `putExtra()` e recuperação dos parâmetros recebidos.

Criar e integrar as seguintes Activities, preservando os Composables
existentes:

  -----------------------------------------------------------------------
  Activity                            Responsabilidade
  ----------------------------------- -----------------------------------
  `MainActivity`                      Entrada do aplicativo, início e
                                      acesso às áreas principais

  `ListagemActivity`                  Consulta, busca e filtros de
                                      objetos

  `DetalheActivity`                   Exibição dos detalhes de um objeto

  `CadastroActivity`                  Cadastro e edição de objetos

  `ScannerActivity`                   Captura da fotografia, análise
                                      visual e recursos de ML Kit
  -----------------------------------------------------------------------

Diretrizes:

-   Cada Activity deve ter uma finalidade real e conteúdo funcional.
-   Reutilizar os Composables existentes em vez de duplicar telas.
-   Usar Intents explícitos para navegar entre Activities.
-   Usar `putExtra()` para transmitir IDs de objetos, modo de edição,
    caminho de imagem ou dados necessários.
-   Recuperar e validar os extras na Activity de destino.
-   Não transmitir objetos complexos inteiros quando um ID ou caminho
    for suficiente.
-   Ao retornar de cadastro/edição, atualizar a listagem e os
    indicadores.
-   Preservar login demonstrativo, dashboard, gerenciamento, histórico e
    informações. Eles podem permanecer como destinos internos dentro das
    Activities responsáveis, desde que todos os fluxos continuem
    funcionais.
-   Evitar criar Activities adicionais sem necessidade.

### Fluxo de referência

``` text
MainActivity
  ├── ListagemActivity
  │     └── DetalheActivity
  └── CadastroActivity
        └── ScannerActivity
              └── retorna resultado para CadastroActivity
```

O retorno do ScannerActivity deve transportar o caminho da fotografia e
os dados sugeridos, ou um identificador temporário seguro. Não persistir
o objeto antes da confirmação no cadastro.

## 9. Banco de dados

Preservar `CeubDatabaseHelper` e as tabelas existentes.

Validar novamente:

-   Criação das duas tabelas relacionadas.
-   PK e FK.
-   `PRAGMA foreign_keys = ON`.
-   CRUD completo pela interface.
-   Consulta `INNER JOIN` apresentada no aplicativo.
-   Persistência após fechar e reabrir o app.
-   Associação correta entre objeto e categoria.
-   Tratamento de falhas de inserção e atualização.

A categoria sugerida pela IA deve corresponder a um registro real da
tabela `categorias`.

Não alterar o banco para armazenar a resposta bruta do modelo. Persistir
somente os dados revisados e confirmados.

## 10. Interface e experiência do funcionário

Manter o padrão visual atual do CEUB Finder e os componentes Material 3.

No cadastro administrativo:

-   Adicionar ação clara **Cadastrar com IA**.
-   Permitir captura e prévia da fotografia.
-   Mostrar estado de análise em andamento.
-   Preencher os campos existentes com sugestões.
-   Identificar visualmente que os campos foram sugeridos pela IA.
-   Permitir edição individual de todos os campos.
-   Manter local encontrado e data como informações manuais.
-   Exibir aviso discreto de que as sugestões precisam ser conferidas.
-   Oferecer ações para refazer análise, limpar sugestões e salvar
    cadastro.
-   Manter o cadastro manual existente como alternativa completa.

Não redesenhar todas as telas sem necessidade. Alterar somente o que for
necessário para integrar a nova experiência e atender às regras de
navegação.

## 11. Identidade visual e dados demonstrativos

-   Preservar a identidade visual já implementada.
-   Conferir a aplicação consistente da paleta institucional indicada
    para o CEUB.
-   Conferir a presença da logomarca na tela inicial e do ícone
    personalizado.
-   Identificar o aplicativo como solução independente/não oficial
    quando aplicável.
-   Utilizar apenas dados fictícios ou não pessoais.
-   Não integrar com sistemas institucionais nem simular integração
    real.

## 12. Organização do código

Separar responsabilidades sem introduzir arquitetura excessivamente
complexa.

Estrutura sugerida:

``` text
com.example.ceubfinder/
├── MainActivity.kt
├── activities/
│   ├── ListagemActivity.kt
│   ├── DetalheActivity.kt
│   ├── CadastroActivity.kt
│   └── ScannerActivity.kt
├── data/
│   ├── database/
│   └── model/
├── ai/
│   ├── ObjectImageAnalyzer.kt
│   ├── ObjectAnalysisResult.kt
│   └── TextRecognitionService.kt
├── camera/
│   └── CameraCaptureManager.kt
├── ui/
│   ├── components/
│   ├── screens/
│   └── theme/
└── util/
    └── FileUtils.kt
```

A estrutura é uma orientação, não uma exigência de mover todos os
arquivos existentes. Evitar mudanças de pacote em massa.

A camada de IA deve isolar dependências do ML Kit da interface. A tela
não deve conter diretamente toda a lógica de inicialização do modelo,
análise, tradução e parsing.

## 13. Validações e testes

### Câmera e fotografia

-   Captura bem-sucedida.
-   Cancelamento da câmera.
-   Falha ao criar ou gravar arquivo.
-   Prévia correta.
-   Persistência do caminho da fotografia.

### IA

-   Objeto simples e facilmente identificável.
-   Objeto com vários elementos no mesmo enquadramento.
-   Objeto parcialmente encoberto.
-   Fotografia desfocada ou escura.
-   Objeto sem marca ou etiqueta.
-   Modelo indisponível.
-   Modelo ainda sendo preparado.
-   Falha de inferência.
-   Resposta incompleta ou inválida.
-   Tradução indisponível.
-   Edição manual dos campos sugeridos.
-   Confirmação do cadastro após revisão.

### Navegação

-   As cinco Activities registradas no Manifest.
-   Intents explícitos.
-   Extras enviados e recuperados corretamente.
-   Retorno do ScannerActivity ao CadastroActivity.
-   Atualização de listagem após cadastro e edição.
-   Botão voltar e ciclo de vida.

### SQLite

-   Inserção, consulta, atualização e exclusão.
-   Integridade da FK.
-   INNER JOIN.
-   Persistência após encerramento e reabertura.
-   Cadastro manual e cadastro assistido pela IA.

## 14. Documentação técnica e operacional

Criar documentação em português contendo:

-   Identificação e objetivo do CEUB Finder.
-   Público-alvo e problema operacional atendido.
-   Funcionalidades e fluxo de navegação.
-   Descrição das Activities.
-   Identidade visual.
-   Estrutura do SQLite, tabelas, campos, PK, FK e relacionamento.
-   Exemplo de consulta INNER JOIN.
-   Descrição do fluxo de captura e análise visual.
-   Tecnologia on-device utilizada e explicação do processamento local.
-   Como a resposta é convertida em sugestões de cadastro.
-   Como a tradução para português é realizada, se utilizada.
-   Limitações de compatibilidade dos modelos e tratamento de fallback.
-   Papel do funcionário na revisão e confirmação.
-   Capturas de tela e evidências reais da execução.

A documentação não deve afirmar que a IA identifica com certeza marca,
modelo, material ou qualquer atributo que não possa ser confirmado
visualmente. Não declarar funcionalidades como concluídas sem que
estejam implementadas e testadas.

## 15. Critérios de conclusão

A evolução estará concluída quando:

-   [ ] As funcionalidades atuais continuarem operacionais.
-   [ ] Existirem cinco Activities funcionais e registradas no Manifest.
-   [ ] A navegação entre Activities utilizar Intents explícitos e
    extras.
-   [ ] O funcionário conseguir capturar uma fotografia pela câmera.
-   [ ] A fotografia for salva no armazenamento interno.
-   [ ] O aplicativo verificar a disponibilidade do modelo on-device.
-   [ ] A IA gerar sugestões de nome, descrição, categoria e
    características visuais quando suportado.
-   [ ] As sugestões forem apresentadas em português para o funcionário.
-   [ ] Os campos puderem ser revisados e editados.
-   [ ] O local do achado continuar sendo informado manualmente.
-   [ ] O funcionário confirmar antes de salvar.
-   [ ] Os dados confirmados forem persistidos no SQLite existente.
-   [ ] O cadastro manual continuar funcionando.
-   [ ] Falhas ou incompatibilidade do modelo não impedirem o uso do
    aplicativo.
-   [ ] CRUD, PK/FK, INNER JOIN e persistência estiverem testados.
-   [ ] O projeto compilar e o APK instalar e executar em dispositivo de
    teste.
-   [ ] A documentação refletir fielmente o comportamento implementado.

## 16. Entrega do trabalho de desenvolvimento

Ao concluir:

1.  Apresentar resumo das alterações realizadas.
2.  Listar arquivos criados, modificados e removidos.
3.  Explicar decisões técnicas relevantes e limitações encontradas.
4.  Informar quais testes foram executados e seus resultados.
5.  Informar claramente qualquer funcionalidade que dependa de
    dispositivo compatível.
6.  Não declarar sucesso de build, teste ou execução sem ter
    efetivamente executado a verificação.
7.  Entregar o projeto Android Studio completo, preservando a capacidade
    de abrir, sincronizar, compilar e executar.
