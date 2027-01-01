<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet xmlns:axf="http://www.antennahouse.com/names/XSL/Extensions"
                xmlns:fo="http://www.w3.org/1999/XSL/Format"
                xmlns:fox="http://xmlgraphics.apache.org/fop/extensions"
                xmlns:pdf="http://xmlgraphics.apache.org/fop/extensions/pdf"
                xmlns:xs="http://www.w3.org/2001/XMLSchema"
                xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
                xmlns:report="urn:mustangproject:validation-report"
                exclude-result-prefixes="report"
                version="2.0">
    <!-- Imports -->
    <xsl:import href="common-xr.xsl"/>
    <xsl:import href="xr-pdf/lib/konstanten.xsl"/>
    <!--
        FO engine used can be specified.
        Specific extensions will be then enabled.
        Supported values are:
            axf - Antenna House XSL Formatter
            fop - Apache FOP
    -->
    <xsl:param name="foengine"/>
    <xsl:param name="axf.extensions"
               select="if ($foengine eq 'axf') then true() else false()"/>
    <xsl:param name="fop.extensions"
               select="if ($foengine eq 'fop') then true() else false()"/>
    <!--
        Texts of the report, the language is set with the parameter lang (de, en or fr) of functions.xsl.
        The messages of the validation rules are not translated.
    -->
    <xsl:variable name="texts">
        <text key="title"
              de="Prüfbericht"
              en="Validation report"
              fr="Rapport de validation"/>
        <text key="application"
              de="Angaben zur Prüfanwendung"
              en="Validation software"
              fr="Logiciel de validation"/>
        <text key="name"
              de="Name:"
              en="Name:"
              fr="Nom&#160;:"/>
        <text key="version"
              de="Version:"
              en="Version:"
              fr="Version&#160;:"/>
        <text key="document"
              de="Angaben zum geprüften Dokument"
              en="Validated document"
              fr="Document validé"/>
        <text key="reference"
              de="Referenz:"
              en="Reference:"
              fr="Référence&#160;:"/>
        <text key="time"
              de="Zeitpunkt der Prüfung:"
              en="Time of validation:"
              fr="Date et heure&#160;:"/>
        <text key="doctype"
              de="Erkannter Dokumenttyp:"
              en="Detected document type:"
              fr="Type de document détecté&#160;:"/>
        <text key="pdf"
              de="ZUGFeRD-PDF: "
              en="ZUGFeRD PDF: "
              fr="PDF ZUGFeRD&#160;: "/>
        <text key="pdf.valid"
              de="Das ZUGFeRD-PDF ist valide."
              en="The ZUGFeRD PDF is valid."
              fr="Le PDF ZUGFeRD est valide."/>
        <text key="pdf.invalid"
              de="Das ZUGFeRD-PDF ist nicht valide."
              en="The ZUGFeRD PDF is not valid."
              fr="Le PDF ZUGFeRD n'est pas valide."/>
        <text key="xml"
              de="E-Rechnung XML: "
              en="E-invoice XML: "
              fr="XML de la facture électronique&#160;: "/>
        <text key="xml.valid"
              de="Das XML ist valide."
              en="The XML is valid."
              fr="Le XML est valide."/>
        <text key="xml.invalid"
              de="Das XML ist nicht valide."
              en="The XML is not valid."
              fr="Le XML n'est pas valide."/>
        <text key="assessment"
              de="Bewertung: "
              en="Assessment: "
              fr="Évaluation&#160;: "/>
        <text key="result.valid"
              de="Es wird empfohlen, das Dokument anzunehmen und es weiterzuverarbeiten."
              en="It is recommended to accept the document and to process it further."
              fr="Il est recommandé d'accepter le document et de poursuivre son traitement."/>
        <text key="result.invalid"
              de="Es wird empfohlen, das Dokument zurückzuweisen."
              en="It is recommended to reject the document."
              fr="Il est recommandé de rejeter le document."/>
        <text key="details"
              de="Validierungsergebnisse im Detail:"
              en="Validation results in detail:"
              fr="Résultats détaillés de la validation&#160;:"/>
        <text key="fired"
              de="Ausgeführte Regeln: "
              en="Rules executed: "
              fr="Règles exécutées&#160;: "/>
        <text key="failed"
              de="davon fehlgeschlagen: "
              en="of which failed: "
              fr="dont en échec&#160;: "/>
        <text key="type"
              de="Type"
              en="Type"
              fr="Type"/>
        <text key="code"
              de="Code"
              en="Code"
              fr="Code"/>
        <text key="severity"
              de="Schwere"
              en="Severity"
              fr="Gravité"/>
        <text key="text"
              de="Text"
              en="Text"
              fr="Texte"/>
        <text key="nomessages"
              de="Es gibt keine Hinweise, Warnungen oder Fehler."
              en="There are no notices, warnings or errors."
              fr="Il n'y a ni remarque, ni alerte, ni erreur."/>
        <text key="error"
              de="Fehler"
              en="Error"
              fr="Erreur"/>
        <text key="warning"
              de="Warnung"
              en="Warning"
              fr="Alerte"/>
        <text key="notice"
              de="Hinweis"
              en="Notice"
              fr="Remarque"/>
        <text key="path"
              de="Pfad: "
              en="Path: "
              fr="Chemin&#160;: "/>
        <text key="clause"
              de="Klausel"
              en="Clause"
              fr="Clause"/>
        <text key="rule"
              de="Regel"
              en="Rule"
              fr="Règle"/>
        <text key="locations"
              de="Fehlerhafte Stellen"
              en="Locations with errors"
              fr="Emplacements en erreur"/>
        <text key="more.one"
              de="(und # weitere fehlerhafte Stelle)"
              en="(and # more location with an error)"
              fr="(et # autre emplacement en erreur)"/>
        <text key="more.many"
              de="(und # weitere fehlerhafte Stellen)"
              en="(and # more locations with errors)"
              fr="(et # autres emplacements en erreur)"/>
    </xsl:variable>
    <xsl:function name="report:text">
        <xsl:param name="key"/>
        <xsl:sequence select="string($texts/text[@key = $key]/@*[local-name() = $lang])"/>
    </xsl:function>
    <xsl:variable name="xml_result_color">
        <xsl:if test="/validation/xml/summary/@status = 'valid'">
            <xsl:text>green</xsl:text>
        </xsl:if>
        <xsl:if test="/validation/xml/summary/@status = 'invalid'">
            <xsl:text>red</xsl:text>
        </xsl:if>
    </xsl:variable>
    <xsl:variable name="xml_result_text">
        <xsl:if test="/validation/xml/summary/@status = 'valid'">
            <xsl:value-of select="report:text('xml.valid')"/>
        </xsl:if>
        <xsl:if test="/validation/xml/summary/@status = 'invalid'">
            <xsl:value-of select="report:text('xml.invalid')"/>
        </xsl:if>
    </xsl:variable>
    <xsl:variable name="pdf_result_color">
        <xsl:if test="/validation/pdf/summary/@status = 'valid'">
            <xsl:text>green</xsl:text>
        </xsl:if>
        <xsl:if test="/validation/pdf/summary/@status = 'invalid'">
            <xsl:text>red</xsl:text>
        </xsl:if>
    </xsl:variable>
    <xsl:variable name="pdf_result_text">
        <xsl:if test="/validation/pdf/summary/@status = 'valid'">
            <xsl:value-of select="report:text('pdf.valid')"/>
        </xsl:if>
        <xsl:if test="/validation/pdf/summary/@status = 'invalid'">
            <xsl:value-of select="report:text('pdf.invalid')"/>
        </xsl:if>
    </xsl:variable>
    <xsl:variable name="result_color">
        <xsl:if test="/validation/summary/@status = 'valid'">
            <xsl:text>green</xsl:text>
        </xsl:if>
        <xsl:if test="/validation/summary/@status = 'invalid'">
            <xsl:text>red</xsl:text>
        </xsl:if>
    </xsl:variable>
    <xsl:variable name="result_text">
        <xsl:if test="/validation/summary/@status = 'valid'">
            <xsl:value-of select="report:text('result.valid')"/>
        </xsl:if>
        <xsl:if test="/validation/summary/@status = 'invalid'">
            <xsl:value-of select="report:text('result.invalid')"/>
        </xsl:if>
    </xsl:variable>
    <xsl:template match="validation">
        <fo:root language="{$lang}"
                 font-family="{$fontSans}">
            <fo:layout-master-set>
                <fo:simple-page-master master-name="DIN-A4"
                                       page-height="297mm"
                                       page-width="210mm">
                    <fo:region-body region-name="body"
                                    margin="20mm 10mm 20mm 20mm"/>
                </fo:simple-page-master>
            </fo:layout-master-set>
            <fo:page-sequence master-reference="DIN-A4">
                <fo:flow flow-name="body">
                    <fo:table table-layout="fixed"
                              width="100%">
                        <fo:table-column column-width="proportional-column-width(1)"/>
                        <fo:table-column column-width="30mm"/>
                        <fo:table-body>
                            <fo:table-row>
                                <fo:table-cell display-align="after">
                                    <fo:block font-size="24px"
                                              font-weight="bold">
                                        <xsl:value-of select="report:text('title')"/>
                                    </fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block text-align="right"
                                              line-height="0">
                                        <fo:external-graphic src="url('classpath:images/mustang_logo.svg')"
                                                             content-height="16mm"
                                                             content-width="scale-to-fit"
                                                             scaling="uniform"
                                                             fox:alt-text="Mustang"/>
                                    </fo:block>
                                </fo:table-cell>
                            </fo:table-row>
                        </fo:table-body>
                    </fo:table>
                    <xsl:call-template name="SubHeader">
                        <xsl:with-param name="text"
                                        select="report:text('application')"/>
                        <xsl:with-param name="color"
                                        select="'black'"/>
                    </xsl:call-template>
                    <fo:table>
                        <fo:table-column border-style="none"/>
                        <fo:table-column column-width="70%"
                                         border-style="none"/>
                        <fo:table-body>
                            <fo:table-row>
                                <fo:table-cell>
                                    <fo:block text-align="left"><xsl:value-of select="report:text('name')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block text-align="right">mustangproject.org</fo:block>
                                </fo:table-cell>
                            </fo:table-row>
                            <fo:table-row>
                                <fo:table-cell>
                                    <fo:block text-align="left"><xsl:value-of select="report:text('version')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block text-align="right">
                                        <xsl:value-of select="./xml/info/validator/@version"/>
                                    </fo:block>
                                </fo:table-cell>
                            </fo:table-row>
                        </fo:table-body>
                    </fo:table>
                    <xsl:call-template name="SubHeader">
                        <xsl:with-param name="text"
                                        select="report:text('document')"/>
                        <xsl:with-param name="color"
                                        select="'black'"/>
                    </xsl:call-template>
                    <fo:table>
                        <fo:table-column border-style="none"/>
                        <fo:table-column column-width="70%"
                                         border-style="none"/>
                        <fo:table-body>
                            <fo:table-row>
                                <fo:table-cell>
                                    <fo:block text-align="left"><xsl:value-of select="report:text('reference')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block text-align="right">
                                        <xsl:value-of select="./@filename"/>
                                    </fo:block>
                                </fo:table-cell>
                            </fo:table-row>
                            <fo:table-row>
                                <fo:table-cell>
                                    <fo:block text-align="left"><xsl:value-of select="report:text('time')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block text-align="right">
                                        <xsl:value-of select="./@datetime"/>
                                    </fo:block>
                                </fo:table-cell>
                            </fo:table-row>
                            <fo:table-row>
                                <fo:table-cell>
                                    <fo:block text-align="left"><xsl:value-of select="report:text('doctype')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block text-align="right">
                                        <xsl:call-template name="EnableLineBreaks">
                                            <xsl:with-param name="text"
                                                            select="./xml/info/profile"/>
                                            <xsl:with-param name="separator"
                                                            select="'#'"/>
                                        </xsl:call-template>
                                    </fo:block>
                                </fo:table-cell>
                            </fo:table-row>
                        </fo:table-body>
                    </fo:table>
                    <xsl:apply-templates select="./pdf"/>
                    <xsl:apply-templates select="./xml"/>
                    <!--
                    <xsl:call-template name="SubHeader">
                        <xsl:with-param name="text"
                                        select=="'Konformitätsprüfung:'"/>
                        <xsl:with-param name="color"
                                        select=="'black'"/>
                    </xsl:call-template>
                    -->
                    <xsl:call-template name="SubHeader">
                        <xsl:with-param name="text"
                                        select="concat(report:text('assessment'), $result_text)"/>
                        <xsl:with-param name="color"
                                        select="$result_color"/>
                    </xsl:call-template>
                    <fo:block><xsl:value-of select="report:text('details')"/></fo:block>
                    <fo:block><xsl:value-of select="report:text('fired')"/><xsl:value-of select="/validation/xml/info/rules/fired"/></fo:block>
                    <fo:block><xsl:value-of select="report:text('failed')"/><xsl:value-of select="/validation/xml/info/rules/failed"/></fo:block>
                    <fo:table>
                        <fo:table-column border-style="solid"/>
                        <fo:table-column border-style="solid"/>
                        <fo:table-column border-style="solid"/>
                        <fo:table-column border-style="solid"
                                         column-width="68%"/>
                        <fo:table-header>
                            <fo:table-row background-color="#E0E0E0"
                                          font-weight="bold"
                                          border-style="solid">
                                <fo:table-cell>
                                    <fo:block margin="0mm"
                                              padding="1mm"><xsl:value-of select="report:text('type')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block margin="0mm"
                                              padding="1mm"><xsl:value-of select="report:text('code')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block margin="0mm"
                                              padding="1mm"><xsl:value-of select="report:text('severity')"/></fo:block>
                                </fo:table-cell>
                                <fo:table-cell>
                                    <fo:block margin="0mm"
                                              padding="1mm"><xsl:value-of select="report:text('text')"/></fo:block>
                                </fo:table-cell>
                            </fo:table-row>
                        </fo:table-header>
                        <fo:table-body page-break-after="auto"
                                       page-break-before="auto"
                                       page-break-inside="avoid">
                            <xsl:choose>
                                <xsl:when test="./pdf/messages|./xml/messages|./messages">
                                    <xsl:apply-templates select="./pdf/messages|./xml/messages|./messages"/>
                                </xsl:when>
                                <xsl:otherwise>
                                    <fo:table-row border-style="solid"
                                                  font-size="12px">
                                        <fo:table-cell number-columns-spanned="4">
                                            <fo:block margin="0mm"
                                                      padding="1mm"
                                                      text-align="center"><xsl:value-of select="report:text('nomessages')"/></fo:block>
                                        </fo:table-cell>
                                    </fo:table-row>
                                </xsl:otherwise>
                            </xsl:choose>
                        </fo:table-body>
                    </fo:table>
                </fo:flow>
            </fo:page-sequence>
        </fo:root>
    </xsl:template>
    <xsl:template match="notice|warning|error|exception|fatal">
        <xsl:variable name="msg_color">
            <xsl:choose>
                <xsl:when test="name() = 'error' or name() = 'exception' or name() = 'fatal'">
                    <xsl:text>red</xsl:text>
                </xsl:when>
                <xsl:when test="name() = 'warning'">
                    <xsl:text>orange</xsl:text>
                </xsl:when>
                <xsl:otherwise>
                    <xsl:text>black</xsl:text>
                </xsl:otherwise>
            </xsl:choose>
        </xsl:variable>
        <xsl:variable name="msg_label">
            <xsl:choose>
                <xsl:when test="name() = 'error' or name() = 'exception' or name() = 'fatal'">
                    <xsl:value-of select="report:text('error')"/>
                </xsl:when>
                <xsl:when test="name() = 'warning'">
                    <xsl:value-of select="report:text('warning')"/>
                </xsl:when>
                <xsl:otherwise>
                    <xsl:value-of select="report:text('notice')"/>
                </xsl:otherwise>
            </xsl:choose>
        </xsl:variable>
        <xsl:variable name="msg_text">
            <xsl:choose>
                <xsl:when test="contains(., ' [ID ')">
                    <xsl:value-of select="substring-before(., ' [ID')"/>
                </xsl:when>
                <xsl:otherwise>
                    <xsl:value-of select="."/>
                </xsl:otherwise>
            </xsl:choose>
        </xsl:variable>
        <xsl:variable name="rows-spanned">
            <xsl:choose>
                <xsl:when test="./@location">
                    <xsl:value-of select="'2'"/>
                </xsl:when>
                <xsl:otherwise>
                    <xsl:value-of select="'1'"/>
                </xsl:otherwise>
            </xsl:choose>
        </xsl:variable>
        <fo:table-row border-style="solid"
                      font-size="12px"
                      keep-with-previous="auto"
                      keep-with-next="always">
            <fo:table-cell number-rows-spanned="{$rows-spanned}">
                <fo:block margin="0mm"
                          padding="1mm">
                    <xsl:value-of select="./@type"/>
                </fo:block>
            </fo:table-cell>
            <fo:table-cell>
                <fo:block margin="0mm"
                          padding="1mm">
                    <!-- the rule ID, messages contain e.g. "([ID BR-02] from ...)" -->
                    <xsl:call-template name="IntersperseWithZeroSpaces">
                        <xsl:with-param name="str"
                                        select="substring-before(substring-after(., '[ID '), ']')"/>
                    </xsl:call-template>
                </fo:block>
            </fo:table-cell>
            <fo:table-cell>
                <fo:block color="{$msg_color}"
                          margin="0mm"
                          padding="1mm">
                    <xsl:value-of select="$msg_label"/>
                </fo:block>
            </fo:table-cell>
            <fo:table-cell>
                <fo:block color="{$msg_color}"
                          margin="0mm"
                          padding="1mm">
                    <!-- wrap between words, only allow breaks inside a word that may be wider than the column -->
                    <xsl:analyze-string select="$msg_text"
                                        regex="\S{{31,}}">
                        <xsl:matching-substring>
                            <xsl:call-template name="IntersperseWithZeroSpaces">
                                <xsl:with-param name="str" select="."/>
                            </xsl:call-template>
                        </xsl:matching-substring>
                        <xsl:non-matching-substring>
                            <xsl:value-of select="."/>
                        </xsl:non-matching-substring>
                    </xsl:analyze-string>
                </fo:block>
            </fo:table-cell>
        </fo:table-row>
        <xsl:if test="./@location">
            <fo:table-row border-style="solid"
                          font-size="8px"
                          keep-with-previous="always"
                          keep-with-next="auto">
                <fo:table-cell number-columns-spanned="3">
                    <fo:block color="{$msg_color}"
                              margin="0mm"
                              padding="1mm">
                        <fo:block font-size="12px">
                            <xsl:value-of select="report:text('path')"/>
                        </fo:block>
                        <xsl:call-template name="EnableLineBreaks">
                            <xsl:with-param name="text"
                                            select="./@location"/>
                            <xsl:with-param name="separator"
                                            select="'/'"/>
                        </xsl:call-template>
                    </fo:block>
                </fo:table-cell>
            </fo:table-row>
        </xsl:if>
    </xsl:template>
    <xsl:template match="pdf">
        <xsl:call-template name="SubHeader">
            <xsl:with-param name="text"
                            select="concat(report:text('pdf'), $pdf_result_text)"/>
            <xsl:with-param name="color"
                            select="$pdf_result_color"/>
        </xsl:call-template>
        <xsl:apply-templates select="./report/jobs/job/validationReport"/>
    </xsl:template>
    <xsl:template match="validationReport">
        <fo:block font-size="12px"
                  margin-bottom="5px">
            <xsl:value-of select="@profileName"/>
            <xsl:text>: </xsl:text>
            <xsl:value-of select="@statement"/>
        </fo:block>
        <xsl:if test="./details/rule">
            <fo:table>
                <fo:table-column border-style="solid"
                                 column-width="20%"/>
                <fo:table-column border-style="solid"
                                 column-width="30%"/>
                <fo:table-column border-style="solid"
                                 column-width="50%"/>
                <fo:table-header>
                    <fo:table-row background-color="#E0E0E0"
                                  font-weight="bold"
                                  border-style="solid">
                        <fo:table-cell>
                            <fo:block margin="0mm"
                                      padding="1mm"><xsl:value-of select="report:text('clause')"/></fo:block>
                        </fo:table-cell>
                        <fo:table-cell>
                            <fo:block margin="0mm"
                                      padding="1mm"><xsl:value-of select="report:text('rule')"/></fo:block>
                        </fo:table-cell>
                        <fo:table-cell>
                            <fo:block margin="0mm"
                                      padding="1mm"><xsl:value-of select="report:text('locations')"/></fo:block>
                        </fo:table-cell>
                    </fo:table-row>
                </fo:table-header>
                <fo:table-body page-break-after="auto"
                               page-break-before="auto"
                               page-break-inside="avoid">
                    <xsl:apply-templates select="./details/rule"/>
                </fo:table-body>
            </fo:table>
        </xsl:if>
    </xsl:template>
    <xsl:template match="rule">
        <fo:table-row border-style="solid"
                      font-size="11px"
                      keep-with-previous="auto"
                      keep-with-next="always">
            <fo:table-cell>
                <fo:block color="red"
                          margin="0mm"
                          padding="1mm">
                    <xsl:value-of select="@specification"/>
                    <xsl:text> </xsl:text>
                    <xsl:value-of select="@clause"/>
                    <xsl:text> (</xsl:text>
                    <xsl:value-of select="@testNumber"/>
                    <xsl:text>)</xsl:text>
                </fo:block>
            </fo:table-cell>
            <fo:table-cell>
                <fo:block margin="0mm"
                          padding="1mm">
                    <xsl:value-of select="./description"/>
                </fo:block>
            </fo:table-cell>
            <fo:table-cell>
                <xsl:apply-templates select="./check[1]"/>
                <xsl:if test="count(./check) &gt; 1">
                    <fo:block font-size="8px"
                              font-style="italic"
                              margin="0mm"
                              padding="0mm 1mm 1mm 1mm">
                        <xsl:variable name="more"
                                      select="count(./check) - 1"/>
                        <xsl:value-of select="replace(report:text(if ($more eq 1) then 'more.one' else 'more.many'), '#', string($more))"/>
                    </fo:block>
                </xsl:if>
            </fo:table-cell>
        </fo:table-row>
    </xsl:template>
    <xsl:template match="check">
        <fo:block color="red"
                  margin="0mm"
                  padding="1mm 1mm 0mm 1mm">
            <xsl:value-of select="./errorMessage"/>
        </fo:block>
        <fo:block font-size="8px"
                  margin="0mm"
                  padding="0mm 1mm 2mm 1mm">
            <xsl:call-template name="EnableLineBreaks">
                <xsl:with-param name="text"
                                select="./context"/>
                <xsl:with-param name="separator"
                                select="'/'"/>
            </xsl:call-template>
        </fo:block>
    </xsl:template>
    <xsl:template match="xml">
        <xsl:call-template name="SubHeader">
            <xsl:with-param name="text"
                            select="concat(report:text('xml'), $xml_result_text)"/>
            <xsl:with-param name="color"
                            select="$xml_result_color"/>
        </xsl:call-template>
    </xsl:template>
    <xsl:template name="SubHeader">
        <xsl:param name="text"/>
        <xsl:param name="color"/>
        <fo:block color="{$color}"
                  background-color="#E0E0E0"
                  margin-bottom="10px"
                  padding="3px"
                  font-weight="bold"
                  margin-top="10px">
            <xsl:value-of select="$text"/>
        </fo:block>
    </xsl:template>
    <xsl:template name="EnableLineBreaks">
        <xsl:param name="text"/>
        <xsl:param name="separator"/>
        <xsl:for-each select="tokenize($text, $separator)">
            <xsl:choose>
                <xsl:when test="position() eq 1">
                    <fo:block>
                        <xsl:value-of select="."/>
                    </fo:block>
                </xsl:when>
                <xsl:otherwise>
                    <fo:block>
                        <xsl:value-of select="concat($separator, .)"/>
                    </fo:block>
                </xsl:otherwise>
            </xsl:choose>
        </xsl:for-each>
    </xsl:template>
    <xsl:template name="IntersperseWithZeroSpaces">
      <xsl:param name="str"/>
      <xsl:variable name="spacechars">
          &#x9;&#xA;
          &#x2000;&#x2001;&#x2002;&#x2003;&#x2004;&#x2005;
          &#x2006;&#x2007;&#x2008;&#x2009;&#x200A;&#x200B;
      </xsl:variable>
      <xsl:if test="string-length($str) &gt; 0">
        <xsl:variable name="c1" select="substring($str, 1, 1)"/>
        <xsl:variable name="c2" select="substring($str, 2, 1)"/>

        <xsl:value-of select="$c1"/>
        <xsl:if test="$c2 != '' and
            not(contains($spacechars, $c1) or
            contains($spacechars, $c2))">
            <xsl:text>&#x200B;</xsl:text>
        </xsl:if>

        <xsl:call-template name="IntersperseWithZeroSpaces">
          <xsl:with-param name="str" select="substring($str, 2)"/>
        </xsl:call-template>
      </xsl:if>
    </xsl:template> 
</xsl:stylesheet>
