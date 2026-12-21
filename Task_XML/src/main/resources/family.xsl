<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
  <xsl:output method="html" encoding="UTF-8" indent="yes"/>
  <xsl:key name="person" match="person" use="@id"/>

  <xsl:template match="/people">
    <xsl:variable name="chosen" select="person[father and mother and (brother or sister)
      and key('person',father|mother)[father or mother]][1]"/>
    <html lang="ru">
      <head>
        <title>Семья <xsl:value-of select="$chosen/lastName"/></title>
        <style>
          body {font:16px/1.5 system-ui; background:#f2f5f6; color:#183747; margin:4% auto; max-width:1100px}
          main {display:grid; grid-template-columns:repeat(auto-fit,minmax(320px,1fr)); gap:16px}
          article {background:white; border-radius:12px; padding:24px}
          article:first-child {border-top:5px solid #148272}
          h2 {margin:4px 0 16px}
          small,dt {color:#11685d}
          dl {display:grid; grid-template-columns:105px 1fr}
          dt,dd {margin:0; border-top:1px solid #eee; padding:5px 0}
        </style>
      </head>
      <body>
        <h1>Семья <xsl:value-of select="$chosen/lastName"/></h1>
        <xsl:if test="not($chosen)">Человек с указанными родственниками не найден.</xsl:if>
        <main>
          <xsl:for-each select="$chosen">
            <xsl:apply-templates select="."><xsl:with-param name="role" select="'Выбранный человек'"/></xsl:apply-templates>
            <xsl:apply-templates select="key('person',father)"><xsl:with-param name="role" select="'Отец'"/></xsl:apply-templates>
            <xsl:apply-templates select="key('person',mother)"><xsl:with-param name="role" select="'Мать'"/></xsl:apply-templates>
            <xsl:apply-templates select="key('person',brother)"><xsl:with-param name="role" select="'Брат'"/></xsl:apply-templates>
            <xsl:apply-templates select="key('person',sister)"><xsl:with-param name="role" select="'Сестра'"/></xsl:apply-templates>
          </xsl:for-each>
        </main>
      </body>
    </html>
  </xsl:template>

  <xsl:template match="person">
    <xsl:param name="role"/>
    <xsl:variable name="parents" select="key('person',father|mother)"/>
    <article>
      <small><xsl:value-of select="$role"/> · <xsl:choose>
        <xsl:when test="@gender='M'">мужской</xsl:when>
        <xsl:otherwise>женский</xsl:otherwise>
      </xsl:choose></small>
      <h2><xsl:value-of select="concat(firstName,' ',lastName)"/></h2>
      <dl>
        <dt>Отец</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="father"/></xsl:call-template></dd>
        <dt>Мать</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="mother"/></xsl:call-template></dd>
        <dt>Братья</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="brother"/></xsl:call-template></dd>
        <dt>Сёстры</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="sister"/></xsl:call-template></dd>
        <dt>Сыновья</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="son"/></xsl:call-template></dd>
        <dt>Дочери</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="daughter"/></xsl:call-template></dd>
        <dt>Дедушки</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="$parents/father"/></xsl:call-template></dd>
        <dt>Бабушки</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="$parents/mother"/></xsl:call-template></dd>
        <dt>Дяди</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="$parents/brother"/></xsl:call-template></dd>
        <dt>Тёти</dt>
        <dd><xsl:call-template name="names"><xsl:with-param name="refs" select="$parents/sister"/></xsl:call-template></dd>
      </dl>
    </article>
  </xsl:template>

  <xsl:template name="names">
    <xsl:param name="refs"/>
    <xsl:if test="not($refs)">—</xsl:if>
    <xsl:for-each select="key('person',$refs)">
      <xsl:if test="position() > 1">, </xsl:if>
      <xsl:value-of select="concat(firstName,' ',lastName)"/>
    </xsl:for-each>
  </xsl:template>
</xsl:stylesheet>
