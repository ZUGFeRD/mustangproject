<?xml version="1.0" encoding="UTF-8"?>
<!--
  Attachments (BT-125) of the XRechnung based visualizations (HTML and PDF).

  File name and MIME type come from the invoice and end up in download links, blob URLs
  and embedded PDF files (GHSA-5mj9-cgm5-f5x2: FOP puts attachment names unescaped into
  JavaScript; a downloaded or opened HTML attachment would run its script). Therefore
  * only the MIME types permitted for attachments (BT-125-1) and XML are offered or
    embedded (xrv:attachment-mime returns '' for all others),
  * the file name is reduced to [A-Za-z0-9._-] and always gets an extension matching
    the MIME type (xrv:attachment-filename).
  The same rules are implemented for the CII visualization in
  visualization-extended/build/common.xsl (templates attMime and attName).
-->
<xsl:stylesheet version="2.0"
  xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
  xmlns:xs="http://www.w3.org/2001/XMLSchema"
  xmlns:xrv="http://www.example.org/XRechnung-Viewer"
  exclude-result-prefixes="xs xrv">

  <!-- the normalized MIME type if it is permitted for attachments, otherwise '' -->
  <xsl:function name="xrv:attachment-mime" as="xs:string">
    <xsl:param name="mime"/>
    <xsl:variable name="m" select="lower-case(normalize-space(string-join(for $x in $mime return string($x), ' ')))"/>
    <xsl:sequence select="if ($m = ('application/pdf', 'image/png', 'image/jpeg', 'text/csv',
                                    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
                                    'application/vnd.oasis.opendocument.spreadsheet',
                                    'application/xml', 'text/xml')) then $m else ''"/>
  </xsl:function>

  <!-- the file name reduced to [A-Za-z0-9._-], with an extension matching the MIME type -->
  <xsl:function name="xrv:attachment-filename" as="xs:string">
    <xsl:param name="name"/>
    <xsl:param name="mime"/>
    <xsl:variable name="replaced" select="replace(normalize-space(string-join(for $x in $name return string($x), ' ')), '[^A-Za-z0-9._\-]', '_')"/>
    <xsl:variable name="safe" select="if ($replaced = '') then 'attachment' else $replaced"/>
    <xsl:variable name="m" select="xrv:attachment-mime($mime)"/>
    <xsl:variable name="ext" select="
      if ($m = 'application/pdf') then '.pdf'
      else if ($m = 'image/png') then '.png'
      else if ($m = 'image/jpeg') then '.jpg'
      else if ($m = 'text/csv') then '.csv'
      else if ($m = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet') then '.xlsx'
      else if ($m = 'application/vnd.oasis.opendocument.spreadsheet') then '.ods'
      else if ($m != '') then '.xml'
      else ''"/>
    <xsl:variable name="lc" select="lower-case($safe)"/>
    <xsl:sequence select="if ($ext = '' or ends-with($lc, $ext) or ($ext = '.jpg' and ends-with($lc, '.jpeg')))
                          then $safe else concat($safe, $ext)"/>
  </xsl:function>

</xsl:stylesheet>
