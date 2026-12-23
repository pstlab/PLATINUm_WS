window.withPlatinumEditor = function (initialize) {
    require.config({ paths: {vs: 'https://cdn.jsdelivr.net/npm/monaco-editor@0.45.0/min/vs'} });
    require(['vs/editor/editor.main'], () => {
        monaco.languages.register({ id: 'ddl' });

        monaco.languages.setMonarchTokensProvider('ddl', {
            tokenizer: {
            root: [
                [/\b(DOMAIN|TEMPORAL_MODULE|PAR_TYPE|COMP_TYPE|COMPONENT|FLEXIBLE|SYNCHRONIZE|VALUE|REQUIREMENT|PROBLEM|AT|MEETS|BEFORE|AFTER|DURING|EQUALS|STARTS|ENDS|OVERLAPS|PRODUCTION|CONSUMPTION|INF|ESTA_LIGHT_MAX_CONSUMPTION)\b/, 'keyword'],
                [/\b[0-9]+\b/, 'number'],
                [/\/\/.*$/, 'comment'],
                [/\/\*/, { token: 'comment', next: '@comment' }],
                [/[a-zA-Z_][\w\-@]*/, 'identifier'],
                [/["][^"]*["]/, 'string'],
                [/[{}\[\]();=.,<>]/, 'delimiter'],
            ],
            comment: [
                [/[^\/*]+/, 'comment'],
                [/\/\*/, 'comment', '@push'],
                ["\\*/", 'comment', '@pop'],
                [/[\/*]/, 'comment']
            ]
            }
        });

        monaco.languages.setLanguageConfiguration('ddl', {
            brackets: [
                ['{', '}'],
                ['[', ']'],
                ['(', ')']
            ],
            autoClosingPairs: [
                { open: '{', close: '}' },
                { open: '[', close: ']' },
                { open: '(', close: ')' },
                { open: '"', close: '"' },
                { open: "'", close: "'" }
            ],
            surroundingPairs: [
                { open: '{', close: '}' },
                { open: '[', close: ']' },
                { open: '(', close: ')' },
                { open: '"', close: '"' },
                { open: "'", close: "'" }
            ],
            colorizedBracketPairs: [
                ['{', '}'],
                ['[', ']'],
                ['(', ')']
            ]
            });


        monaco.languages.registerCompletionItemProvider('ddl', {
            triggerCharacters: [],
            provideCompletionItems: function () {
                const keywords = [
                'DOMAIN', 'TEMPORAL_MODULE', 'PAR_TYPE', 'NumericParameterType',
                'EnumerationParameterType', 'COMP_TYPE', 'COMPONENT', 'SYNCHRONIZE',
                'VALUE', 'PROBLEM', 'REQUIREMENT', 'PRODUCTION', 'CONSUMPTION',
                'FLEXIBLE', //'BOUNDED', 'ESTA_LIGHT', 'ESTA_LIGHT_MAX_CONSUMPTION',
                'MEETS', 'MET-BY', 'BEFORE', 'AFTER', 'EQUALS', 'STARTS', 'FINISHES',
                'DURING', 'CONTAINS', 'OVERLAPS', 'AT', 'AT-START', 'AT-END',
                'SingletonStateVariable'
                ];

                const suggestions = keywords.map(kw => ({
                    label: kw,
                    kind: monaco.languages.CompletionItemKind.Keyword,
                    insertText: kw,
                    documentation: `${kw} keyword`
                }));

                return { suggestions };
            }
        });
        initialize((element, value, options = {}) => monaco.editor.create(element, {
            value, language: 'ddl', theme: 'vs-dark', automaticLayout: true, ...options
        }));
    });
};
