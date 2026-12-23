<?xml version="1.0"?>
<xsl:stylesheet version="2.0"
	xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

	<!-- language of the country names: de, en or fr, as in ZUGFeRDVisualizer -->
	<xsl:param name="lang" select="'de'"/>

	<!-- English and French names, the same as in the CII visualization (visualization-extended);
	     the German names are in code.Country-Codes -->
	<xsl:variable name="country-names">
		<c k="AD" en="Andorra" fr="Andorre"/>
		<c k="AE" en="United Arab Emirates" fr="Émirats arabes unis"/>
		<c k="AF" en="Afghanistan" fr="Afghanistan"/>
		<c k="AG" en="Antigua and Barbuda" fr="Antigua-et-Barbuda"/>
		<c k="AI" en="Anguilla" fr="Anguilla"/>
		<c k="AL" en="Albania" fr="Albanie"/>
		<c k="AM" en="Armenia" fr="Arménie"/>
		<c k="AO" en="Angola" fr="Angola"/>
		<c k="AQ" en="Antarctica" fr="Antarctique"/>
		<c k="AR" en="Argentina" fr="Argentine"/>
		<c k="AS" en="American Samoa" fr="Samoa américaines"/>
		<c k="AT" en="Austria" fr="Autriche"/>
		<c k="AU" en="Australia" fr="Australie"/>
		<c k="AW" en="Aruba" fr="Aruba"/>
		<c k="AX" en="Åland Islands" fr="Åland(les Îles)"/>
		<c k="AZ" en="Azerbaijan" fr="Azerbaïdjan"/>
		<c k="BA" en="Bosnia and Herzegovina" fr="Bosnie-Herzégovine"/>
		<c k="BB" en="Barbados" fr="Barbade"/>
		<c k="BD" en="Bangladesh" fr="Bangladesh"/>
		<c k="BE" en="Belgium" fr="Belgique"/>
		<c k="BF" en="Burkina Faso" fr="Burkina Faso"/>
		<c k="BG" en="Bulgaria" fr="Bulgarie"/>
		<c k="BH" en="Bahrain" fr="Bahreïn"/>
		<c k="BI" en="Burundi" fr="Burundi"/>
		<c k="BJ" en="Benin" fr="Bénin"/>
		<c k="BL" en="Saint Barthélemy" fr="Saint-Barthélemy"/>
		<c k="BM" en="Bermuda" fr="Bermudes"/>
		<c k="BN" en="Brunei Darussalam" fr="Brunéi Darussalam"/>
		<c k="BO" en="Bolivia (Plurinational State of)" fr="Bolivie (État plurinational de)"/>
		<c k="BQ" en="Bonaire, Sint Eustatius and Saba" fr="Bonaire, Saint-Eustache et Saba"/>
		<c k="BR" en="Brazil" fr="Brésil"/>
		<c k="BS" en="Bahamas (The)" fr="Bahamas (Les)"/>
		<c k="BT" en="Bhutan" fr="Bhoutan"/>
		<c k="BV" en="Bouvet Island" fr="Bouvet (l'Île)"/>
		<c k="BW" en="Botswana" fr="Botswana"/>
		<c k="BY" en="Belarus" fr="Bélarus"/>
		<c k="BZ" en="Belize" fr="Belize"/>
		<c k="CA" en="Canada" fr="Canada"/>
		<c k="CC" en="Cocos (Keeling) Islands" fr="Cocos (les Îles)/ Keeling (les Îles)"/>
		<c k="CD" en="Congo (the Democratic Republic of the)" fr="Congo (la République démocratique du)"/>
		<c k="CF" en="Central African Republic" fr="République centrafricaine"/>
		<c k="CG" en="Congo" fr="Congo"/>
		<c k="CH" en="Switzerland" fr="Suisse"/>
		<c k="CI" en="Côte d'Ivoire" fr="Côte d'Ivoire"/>
		<c k="CK" en="Cook Islands" fr="Cook (les Îles)"/>
		<c k="CL" en="Chile" fr="Chili"/>
		<c k="CM" en="Cameroon" fr="Cameroun"/>
		<c k="CN" en="China" fr="Chine"/>
		<c k="CO" en="Colombia" fr="Colombie"/>
		<c k="CR" en="Costa Rica" fr="Costa Rica"/>
		<c k="CU" en="Cuba" fr="Cuba"/>
		<c k="CV" en="Cabo Verde" fr="Cabo Verde"/>
		<c k="CW" en="Curaçao" fr="Curaçao"/>
		<c k="CX" en="Christmas Island" fr="Christmas (l'Île)"/>
		<c k="CY" en="Cyprus" fr="Chypre"/>
		<c k="CZ" en="Czechia" fr="Tchéquie"/>
		<c k="DE" en="Germany" fr="Allemagne"/>
		<c k="DJ" en="Djibouti" fr="Djibouti"/>
		<c k="DK" en="Denmark" fr="Danemark"/>
		<c k="DM" en="Dominica" fr="Dominique"/>
		<c k="DO" en="Dominican Republic" fr="dominicaine (la République)"/>
		<c k="DZ" en="Algeria" fr="Algérie"/>
		<c k="EC" en="Ecuador" fr="Équateur"/>
		<c k="EE" en="Estonia" fr="Estonie"/>
		<c k="EG" en="Egypt" fr="Égypte"/>
		<c k="EH" en="Western Sahara*" fr="Sahara occidental (le)*"/>
		<c k="ER" en="Eritrea" fr="Érythrée"/>
		<c k="ES" en="Spain" fr="Espagne"/>
		<c k="ET" en="Ethiopia" fr="Éthiopie"/>
		<c k="FI" en="Finland" fr="Finlande"/>
		<c k="FJ" en="Fiji" fr="Fidji"/>
		<c k="FK" en="Falkland Islands (the) [Malvinas]" fr="Falkland (les Îles)/Malouines (les Îles)"/>
		<c k="FM" en="Micronesia (Federated States of)" fr="Micronésie (États fédérés de)"/>
		<c k="FO" en="Faroe Islands" fr="Féroé (les Îles)"/>
		<c k="FR" en="France" fr="France"/>
		<c k="GA" en="Gabon" fr="Gabon"/>
		<c k="GB" en="United Kingdom of Great Britain and Northern Ireland" fr="Royaume-Uni de Grande-Bretagne et d'Irlande du Nord"/>
		<c k="GD" en="Grenada" fr="Grenade"/>
		<c k="GE" en="Georgia" fr="Géorgie"/>
		<c k="GF" en="French Guiana" fr="Guyane française (la )"/>
		<c k="GG" en="Guernsey" fr="Guernesey"/>
		<c k="GH" en="Ghana" fr="Ghana"/>
		<c k="GI" en="Gibraltar" fr="Gibraltar"/>
		<c k="GL" en="Greenland" fr="Groenland"/>
		<c k="GM" en="Gambia" fr="Gambie"/>
		<c k="GN" en="Guinea" fr="Guinée"/>
		<c k="GP" en="Guadeloupe" fr="Guadeloupe"/>
		<c k="GQ" en="Equatorial Guinea" fr="Guinée équatoriale"/>
		<c k="GR" en="Greece" fr="Grèce"/>
		<c k="GS" en="South Georgia and the South Sandwich Islands" fr="Géorgie du Sud-et-les Îles Sandwich du Sud"/>
		<c k="GT" en="Guatemala" fr="Guatemala"/>
		<c k="GU" en="Guam" fr="Guam"/>
		<c k="GW" en="Guinea-Bissau" fr="Guinée-Bissau"/>
		<c k="GY" en="Guyana" fr="Guyana"/>
		<c k="HK" en="Hong Kong" fr="Hong Kong"/>
		<c k="HM" en="Heard Island and McDonald Islands" fr="Heard-et-Îles MacDonald (l'Île)"/>
		<c k="HN" en="Honduras" fr="Honduras"/>
		<c k="HR" en="Croatia" fr="Croatie"/>
		<c k="HT" en="Haiti" fr="Haïti"/>
		<c k="HU" en="Hungary" fr="Hongrie"/>
		<c k="ID" en="Indonesia" fr="Indonésie"/>
		<c k="IE" en="Ireland" fr="Irlande"/>
		<c k="IL" en="Israel" fr="Israël"/>
		<c k="IM" en="Isle of Man" fr="Île de Man"/>
		<c k="IN" en="India" fr="Inde"/>
		<c k="IO" en="British Indian Ocean Territory" fr="Indien (le Territoire britannique de l'océan)"/>
		<c k="IQ" en="Iraq" fr="Iraq"/>
		<c k="IR" en="Iran (Islamic Republic of)" fr="Iran (République Islamique d')"/>
		<c k="IS" en="Iceland" fr="Islande"/>
		<c k="IT" en="Italy" fr="Italie"/>
		<c k="JE" en="Jersey" fr="Jersey"/>
		<c k="JM" en="Jamaica" fr="Jamaïque"/>
		<c k="JO" en="Jordan" fr="Jordanie"/>
		<c k="JP" en="Japan" fr="Japon"/>
		<c k="KE" en="Kenya" fr="Kenya"/>
		<c k="KG" en="Kyrgyzstan" fr="Kirghizistan"/>
		<c k="KH" en="Cambodia" fr="Cambodge"/>
		<c k="KI" en="Kiribati" fr="Kiribati"/>
		<c k="KM" en="Comoros" fr="Comores"/>
		<c k="KN" en="Saint Kitts and Nevis" fr="Saint-Kitts-et-Nevis"/>
		<c k="KP" en="Korea (the Democratic People's Republic of)" fr="Corée (la République populaire démocratique de)"/>
		<c k="KR" en="Korea (the Republic of)" fr="Corée (la République de)"/>
		<c k="KW" en="Kuwait" fr="Koweït"/>
		<c k="KY" en="Cayman Islands" fr="Caïmans (les Îles)"/>
		<c k="KZ" en="Kazakhstan" fr="Kazakhstan"/>
		<c k="LA" en="Lao People's Democratic Republic" fr="Lao, République démocratique populaire"/>
		<c k="LB" en="Lebanon" fr="Liban"/>
		<c k="LC" en="Saint Lucia" fr="Sainte-Lucie"/>
		<c k="LI" en="Liechtenstein" fr="Liechtenstein"/>
		<c k="LK" en="Sri Lanka" fr="Sri Lanka"/>
		<c k="LR" en="Liberia" fr="Libéria"/>
		<c k="LS" en="Lesotho" fr="Lesotho"/>
		<c k="LT" en="Lithuania" fr="Lituanie"/>
		<c k="LU" en="Luxembourg" fr="Luxembourg"/>
		<c k="LV" en="Latvia" fr="Lettonie"/>
		<c k="LY" en="Libya" fr="Libye"/>
		<c k="MA" en="Morocco" fr="Maroc"/>
		<c k="MC" en="Monaco" fr="Monaco"/>
		<c k="MD" en="Moldova (the Republic of)" fr="Moldova, République de"/>
		<c k="ME" en="Montenegro" fr="Monténégro"/>
		<c k="MF" en="Saint Martin (French part)" fr="Saint-Martin (partie française)"/>
		<c k="MG" en="Madagascar" fr="Madagascar"/>
		<c k="MH" en="Marshall Islands" fr="Marshall (Îles)"/>
		<c k="MK" en="North Macedonia" fr="Macédoine du Nord"/>
		<c k="ML" en="Mali" fr="Mali"/>
		<c k="MM" en="Myanmar" fr="Myanmar"/>
		<c k="MN" en="Mongolia" fr="Mongolie"/>
		<c k="MO" en="Macao" fr="Macao"/>
		<c k="MP" en="Northern Mariana Islands" fr="Mariannes du Nord (les Îles)"/>
		<c k="MQ" en="Martinique" fr="Martinique"/>
		<c k="MR" en="Mauritania" fr="Mauritanie"/>
		<c k="MS" en="Montserrat" fr="Montserrat"/>
		<c k="MT" en="Malta" fr="Malte"/>
		<c k="MU" en="Mauritius" fr="Maurice"/>
		<c k="MV" en="Maldives" fr="Maldives"/>
		<c k="MW" en="Malawi" fr="Malawi"/>
		<c k="MX" en="Mexico" fr="Mexique"/>
		<c k="MY" en="Malaysia" fr="Malaisie"/>
		<c k="MZ" en="Mozambique" fr="Mozambique"/>
		<c k="NA" en="Namibia" fr="Namibie"/>
		<c k="NC" en="New Caledonia" fr="Nouvelle-Calédonie"/>
		<c k="NE" en="Niger" fr="Niger"/>
		<c k="NF" en="Norfolk Island" fr="Norfolk (l'Île)"/>
		<c k="NG" en="Nigeria" fr="Nigéria"/>
		<c k="NI" en="Nicaragua" fr="Nicaragua"/>
		<c k="NL" en="Netherlands" fr="Pays-Bas"/>
		<c k="NO" en="Norway" fr="Norvège"/>
		<c k="NP" en="Nepal" fr="Népal"/>
		<c k="NR" en="Nauru" fr="Nauru"/>
		<c k="NU" en="Niue" fr="Niue"/>
		<c k="NZ" en="New Zealand" fr="Nouvelle-Zélande"/>
		<c k="OM" en="Oman" fr="Oman"/>
		<c k="PA" en="Panama" fr="Panama"/>
		<c k="PE" en="Peru" fr="Pérou"/>
		<c k="PF" en="French Polynesia" fr="Polynésie française"/>
		<c k="PG" en="Papua New Guinea" fr="Papouasie-Nouvelle-Guinée"/>
		<c k="PH" en="Philippines" fr="Philippines"/>
		<c k="PK" en="Pakistan" fr="Pakistan"/>
		<c k="PL" en="Poland" fr="Pologne"/>
		<c k="PM" en="Saint Pierre and Miquelon" fr="Saint-Pierre-et-Miquelon"/>
		<c k="PN" en="Pitcairn" fr="Pitcairn"/>
		<c k="PR" en="Puerto Rico" fr="Porto Rico"/>
		<c k="PS" en="Palestine, State of" fr="Palestine, État de"/>
		<c k="PT" en="Portugal" fr="Portugal"/>
		<c k="PW" en="Palau" fr="Palaos"/>
		<c k="PY" en="Paraguay" fr="Paraguay"/>
		<c k="QA" en="Qatar" fr="Qatar"/>
		<c k="RE" en="Réunion" fr="Réunion (La)"/>
		<c k="RO" en="Romania" fr="Roumanie"/>
		<c k="RS" en="Serbia" fr="Serbie"/>
		<c k="RU" en="Russian Federation" fr="Russie (la Fédération de)"/>
		<c k="RW" en="Rwanda" fr="Rwanda"/>
		<c k="SA" en="Saudi Arabia" fr="Arabie saoudite"/>
		<c k="SB" en="Solomon Islands" fr="Salomon (Îles)"/>
		<c k="SC" en="Seychelles" fr="Seychelles"/>
		<c k="SD" en="Sudan" fr="Soudan"/>
		<c k="SE" en="Sweden" fr="Suède"/>
		<c k="SG" en="Singapore" fr="Singapour"/>
		<c k="SH" en="Saint Helena, Ascension and Tristan da Cunha" fr="Sainte-Hélène, Ascension et Tristan da Cunha"/>
		<c k="SI" en="Slovenia" fr="Slovénie"/>
		<c k="SJ" en="Svalbard and Jan Mayen" fr="Svalbard et l'Île Jan Mayen"/>
		<c k="SK" en="Slovakia" fr="Slovaquie"/>
		<c k="SL" en="Sierra Leone" fr="Sierra Leone"/>
		<c k="SM" en="San Marino" fr="Saint-Marin"/>
		<c k="SN" en="Senegal" fr="Sénégal"/>
		<c k="SO" en="Somalia" fr="Somalie"/>
		<c k="SR" en="Suriname" fr="Suriname"/>
		<c k="SS" en="South Sudan" fr="Soudan du Sud"/>
		<c k="ST" en="Sao Tome and Principe" fr="Sao Tomé-et-Principe"/>
		<c k="SV" en="El Salvador" fr="El Salvador"/>
		<c k="SX" en="Sint Maarten (Dutch part)" fr="Saint-Martin (partie néerlandaise)"/>
		<c k="SY" en="Syrian Arab Republic" fr="République arabe syrienne"/>
		<c k="SZ" en="Eswatini" fr="Eswatini"/>
		<c k="TC" en="Turks and Caicos Islands" fr="Turks-et-Caïcos (les Îles)"/>
		<c k="TD" en="Chad" fr="Tchad"/>
		<c k="TF" en="French Southern Territories" fr="Terres australes françaises"/>
		<c k="TG" en="Togo" fr="Togo"/>
		<c k="TH" en="Thailand" fr="Thaïlande"/>
		<c k="TJ" en="Tajikistan" fr="Tadjikistan"/>
		<c k="TK" en="Tokelau" fr="Tokelau"/>
		<c k="TL" en="Timor-Leste" fr="Timor-Leste"/>
		<c k="TM" en="Turkmenistan" fr="Turkménistan"/>
		<c k="TN" en="Tunisia" fr="Tunisie"/>
		<c k="TO" en="Tonga" fr="Tonga"/>
		<c k="TR" en="Türkiye" fr="Turquie"/>
		<c k="TT" en="Trinidad and Tobago" fr="Trinité-et-Tobago"/>
		<c k="TV" en="Tuvalu" fr="Tuvalu"/>
		<c k="TW" en="Taiwan (Province of China)" fr="Taïwan (Province de Chine)"/>
		<c k="TZ" en="Tanzania, the United Republic of" fr="Tanzanie, République-Unie de"/>
		<c k="UA" en="Ukraine" fr="Ukraine"/>
		<c k="UG" en="Uganda" fr="Ouganda"/>
		<c k="UM" en="United States Minor Outlying Islands" fr="Îles mineures éloignées des États-Unis"/>
		<c k="US" en="United States of America" fr="États-Unis d'Amérique"/>
		<c k="UY" en="Uruguay" fr="Uruguay"/>
		<c k="UZ" en="Uzbekistan" fr="Ouzbékistan"/>
		<c k="VA" en="Holy See" fr="Saint-Siège"/>
		<c k="VC" en="Saint Vincent and the Grenadines" fr="Saint-Vincent-et-les Grenadines"/>
		<c k="VE" en="Venezuela (Bolivarian Republic of)" fr="Venezuela (République bolivarienne du)"/>
		<c k="VG" en="Virgin Islands (British)" fr="Vierges britanniques (les Îles)"/>
		<c k="VI" en="Virgin Islands (U.S.)" fr="Vierges des États-Unis (les Îles)"/>
		<c k="VN" en="Viet Nam" fr="Viet Nam"/>
		<c k="VU" en="Vanuatu" fr="Vanuatu"/>
		<c k="WF" en="Wallis and Futuna" fr="Wallis-et-Futuna"/>
		<c k="WS" en="Samoa" fr="Samoa"/>
		<c k="YE" en="Yemen" fr="Yémen"/>
		<c k="YT" en="Mayotte" fr="Mayotte"/>
		<c k="ZA" en="South Africa" fr="Afrique du Sud"/>
		<c k="ZM" en="Zambia" fr="Zambie"/>
		<c k="ZW" en="Zimbabwe" fr="Zimbabwe"/>
	</xsl:variable>

	<xsl:template name="code.Country-Codes">
		<xsl:param name="myparam"/>
		<xsl:variable name="myparam.upper" select="upper-case($myparam)"/>
		<xsl:variable name="localized" select="$country-names/c[@k = $myparam.upper]/@*[local-name() = $lang]"/>
		<xsl:choose>
			<xsl:when test="$localized"><xsl:value-of select="$myparam"/> (<xsl:value-of select="$localized"/>)</xsl:when>
      		<xsl:when test="$myparam.upper='AF'"><xsl:value-of select="$myparam"/> (Afghanistan)</xsl:when>
      		<xsl:when test="$myparam.upper='EG'"><xsl:value-of select="$myparam"/> (Ägypten)</xsl:when>
      		<xsl:when test="$myparam.upper='AX'"><xsl:value-of select="$myparam"/> (Ålandinseln)</xsl:when>
      		<xsl:when test="$myparam.upper='AL'"><xsl:value-of select="$myparam"/> (Albanien)</xsl:when>
      		<xsl:when test="$myparam.upper='DZ'"><xsl:value-of select="$myparam"/> (Algerien)</xsl:when>
      		<xsl:when test="$myparam.upper='VI'"><xsl:value-of select="$myparam"/> (Amerikanische Jungferninseln)</xsl:when>
      		<xsl:when test="$myparam.upper='UM'"><xsl:value-of select="$myparam"/> (Amerikanische Überseeinseln, Kleinere)</xsl:when>
      		<xsl:when test="$myparam.upper='AS'"><xsl:value-of select="$myparam"/> (Amerikanisch-Samoa)</xsl:when>
      		<xsl:when test="$myparam.upper='AD'"><xsl:value-of select="$myparam"/> (Andorra)</xsl:when>
      		<xsl:when test="$myparam.upper='AO'"><xsl:value-of select="$myparam"/> (Angola)</xsl:when>
      		<xsl:when test="$myparam.upper='AI'"><xsl:value-of select="$myparam"/> (Anguilla)</xsl:when>
      		<xsl:when test="$myparam.upper='AQ'"><xsl:value-of select="$myparam"/> (Antarktis)</xsl:when>
      		<xsl:when test="$myparam.upper='AG'"><xsl:value-of select="$myparam"/> (Antigua und Barbuda)</xsl:when>
      		<xsl:when test="$myparam.upper='GQ'"><xsl:value-of select="$myparam"/> (Äquatorialguinea)</xsl:when>
      		<xsl:when test="$myparam.upper='SY'"><xsl:value-of select="$myparam"/> (Arabische Republik Syrien)</xsl:when>
      		<xsl:when test="$myparam.upper='AR'"><xsl:value-of select="$myparam"/> (Argentinien)</xsl:when>
      		<xsl:when test="$myparam.upper='AM'"><xsl:value-of select="$myparam"/> (Armenien)</xsl:when>
      		<xsl:when test="$myparam.upper='AW'"><xsl:value-of select="$myparam"/> (Aruba)</xsl:when>
      		<xsl:when test="$myparam.upper='AZ'"><xsl:value-of select="$myparam"/> (Aserbaidschan)</xsl:when>
      		<xsl:when test="$myparam.upper='ET'"><xsl:value-of select="$myparam"/> (Äthiopien)</xsl:when>
      		<xsl:when test="$myparam.upper='AU'"><xsl:value-of select="$myparam"/> (Australien)</xsl:when>
      		<xsl:when test="$myparam.upper='BS'"><xsl:value-of select="$myparam"/> (Bahamas)</xsl:when>
      		<xsl:when test="$myparam.upper='BH'"><xsl:value-of select="$myparam"/> (Bahrain)</xsl:when>
      		<xsl:when test="$myparam.upper='BD'"><xsl:value-of select="$myparam"/> (Bangladesch)</xsl:when>
      		<xsl:when test="$myparam.upper='BB'"><xsl:value-of select="$myparam"/> (Barbados)</xsl:when>
      		<xsl:when test="$myparam.upper='BE'"><xsl:value-of select="$myparam"/> (Belgien)</xsl:when>
      		<xsl:when test="$myparam.upper='BZ'"><xsl:value-of select="$myparam"/> (Belize)</xsl:when>
      		<xsl:when test="$myparam.upper='BJ'"><xsl:value-of select="$myparam"/> (Benin)</xsl:when>
      		<xsl:when test="$myparam.upper='BM'"><xsl:value-of select="$myparam"/> (Bermuda)</xsl:when>
      		<xsl:when test="$myparam.upper='BT'"><xsl:value-of select="$myparam"/> (Bhutan)</xsl:when>
      		<xsl:when test="$myparam.upper='VE'"><xsl:value-of select="$myparam"/> (Bolivarische Republik Venezuela)</xsl:when>
      		<xsl:when test="$myparam.upper='BQ'"><xsl:value-of select="$myparam"/> (Bonaire, St. Eustatius und Saba)</xsl:when>
      		<xsl:when test="$myparam.upper='BA'"><xsl:value-of select="$myparam"/> (Bosnien und Herzegowina)</xsl:when>
      		<xsl:when test="$myparam.upper='BW'"><xsl:value-of select="$myparam"/> (Botsuana)</xsl:when>
      		<xsl:when test="$myparam.upper='BV'"><xsl:value-of select="$myparam"/> (Bouvetinsel)</xsl:when>
      		<xsl:when test="$myparam.upper='BR'"><xsl:value-of select="$myparam"/> (Brasilien)</xsl:when>
      		<xsl:when test="$myparam.upper='VG'"><xsl:value-of select="$myparam"/> (Britische Jungferninseln)</xsl:when>
      		<xsl:when test="$myparam.upper='IO'"><xsl:value-of select="$myparam"/> (Britisches Territorium im Indischen Ozean)</xsl:when>
      		<xsl:when test="$myparam.upper='BN'"><xsl:value-of select="$myparam"/> (Brunei Darussalam)</xsl:when>
      		<xsl:when test="$myparam.upper='BG'"><xsl:value-of select="$myparam"/> (Bulgarien)</xsl:when>
      		<xsl:when test="$myparam.upper='BF'"><xsl:value-of select="$myparam"/> (Burkina Faso)</xsl:when>
      		<xsl:when test="$myparam.upper='BI'"><xsl:value-of select="$myparam"/> (Burundi)</xsl:when>
      		<xsl:when test="$myparam.upper='CV'"><xsl:value-of select="$myparam"/> (Cabo Verde)</xsl:when>
      		<xsl:when test="$myparam.upper='CL'"><xsl:value-of select="$myparam"/> (Chile)</xsl:when>
      		<xsl:when test="$myparam.upper='CN'"><xsl:value-of select="$myparam"/> (China)</xsl:when>
      		<xsl:when test="$myparam.upper='CK'"><xsl:value-of select="$myparam"/> (Cookinseln)</xsl:when>
      		<xsl:when test="$myparam.upper='CR'"><xsl:value-of select="$myparam"/> (Costa Rica)</xsl:when>
      		<xsl:when test="$myparam.upper='CI'"><xsl:value-of select="$myparam"/> (Côte d’Ivoire)</xsl:when>
      		<xsl:when test="$myparam.upper='CW'"><xsl:value-of select="$myparam"/> (Curaçao)</xsl:when>
      		<xsl:when test="$myparam.upper='DK'"><xsl:value-of select="$myparam"/> (Dänemark)</xsl:when>
      		<xsl:when test="$myparam.upper='CD'"><xsl:value-of select="$myparam"/> (Demokratische Republik Kongo)</xsl:when>
      		<xsl:when test="$myparam.upper='KP'"><xsl:value-of select="$myparam"/> (Demokratische Volksrepublik Korea)</xsl:when>
      		<xsl:when test="$myparam.upper='LA'"><xsl:value-of select="$myparam"/> (Demokratische Volksrepublik Laos)</xsl:when>
      		<xsl:when test="$myparam.upper='DE'"><xsl:value-of select="$myparam"/> (Deutschland)</xsl:when>
      		<xsl:when test="$myparam.upper='DM'"><xsl:value-of select="$myparam"/> (Dominica)</xsl:when>
      		<xsl:when test="$myparam.upper='DO'"><xsl:value-of select="$myparam"/> (Dominikanische Republik)</xsl:when>
      		<xsl:when test="$myparam.upper='DJ'"><xsl:value-of select="$myparam"/> (Dschibuti)</xsl:when>
      		<xsl:when test="$myparam.upper='EC'"><xsl:value-of select="$myparam"/> (Ecuador)</xsl:when>
      		<xsl:when test="$myparam.upper='MK'"><xsl:value-of select="$myparam"/> (Nordmazedonien)</xsl:when>
      		<xsl:when test="$myparam.upper='SV'"><xsl:value-of select="$myparam"/> (El Salvador)</xsl:when>
      		<xsl:when test="$myparam.upper='ER'"><xsl:value-of select="$myparam"/> (Eritrea)</xsl:when>
      		<xsl:when test="$myparam.upper='EE'"><xsl:value-of select="$myparam"/> (Estland)</xsl:when>
      		<xsl:when test="$myparam.upper='FK'"><xsl:value-of select="$myparam"/> (Falklandinseln (Malwinen))</xsl:when>
      		<xsl:when test="$myparam.upper='FO'"><xsl:value-of select="$myparam"/> (Färöer)</xsl:when>
      		<xsl:when test="$myparam.upper='FJ'"><xsl:value-of select="$myparam"/> (Fidschi)</xsl:when>
      		<xsl:when test="$myparam.upper='FI'"><xsl:value-of select="$myparam"/> (Finnland)</xsl:when>
      		<xsl:when test="$myparam.upper='FM'"><xsl:value-of select="$myparam"/> (Föderierte Staaten von Mikronesien)</xsl:when>
      		<xsl:when test="$myparam.upper='FR'"><xsl:value-of select="$myparam"/> (Frankreich)</xsl:when>
      		<xsl:when test="$myparam.upper='TF'"><xsl:value-of select="$myparam"/> (Französische Süd- und Antarktisgebiete)</xsl:when>
      		<xsl:when test="$myparam.upper='GF'"><xsl:value-of select="$myparam"/> (Französisch-Guayana)</xsl:when>
      		<xsl:when test="$myparam.upper='PF'"><xsl:value-of select="$myparam"/> (Französisch-Polynesien)</xsl:when>
      		<xsl:when test="$myparam.upper='GA'"><xsl:value-of select="$myparam"/> (Gabun)</xsl:when>
      		<xsl:when test="$myparam.upper='GM'"><xsl:value-of select="$myparam"/> (Gambia)</xsl:when>
      		<xsl:when test="$myparam.upper='GE'"><xsl:value-of select="$myparam"/> (Georgien)</xsl:when>
      		<xsl:when test="$myparam.upper='GH'"><xsl:value-of select="$myparam"/> (Ghana)</xsl:when>
      		<xsl:when test="$myparam.upper='GI'"><xsl:value-of select="$myparam"/> (Gibraltar)</xsl:when>
      		<xsl:when test="$myparam.upper='GD'"><xsl:value-of select="$myparam"/> (Grenada)</xsl:when>
      		<xsl:when test="$myparam.upper='GR'"><xsl:value-of select="$myparam"/> (Griechenland)</xsl:when>
      		<xsl:when test="$myparam.upper='GL'"><xsl:value-of select="$myparam"/> (Grönland)</xsl:when>
      		<xsl:when test="$myparam.upper='GP'"><xsl:value-of select="$myparam"/> (Guadeloupe)</xsl:when>
      		<xsl:when test="$myparam.upper='GU'"><xsl:value-of select="$myparam"/> (Guam)</xsl:when>
      		<xsl:when test="$myparam.upper='GT'"><xsl:value-of select="$myparam"/> (Guatemala)</xsl:when>
      		<xsl:when test="$myparam.upper='GG'"><xsl:value-of select="$myparam"/> (Guernsey)</xsl:when>
      		<xsl:when test="$myparam.upper='GN'"><xsl:value-of select="$myparam"/> (Guinea)</xsl:when>
      		<xsl:when test="$myparam.upper='GW'"><xsl:value-of select="$myparam"/> (Guinea-Bissau)</xsl:when>
      		<xsl:when test="$myparam.upper='GY'"><xsl:value-of select="$myparam"/> (Guyana)</xsl:when>
      		<xsl:when test="$myparam.upper='HT'"><xsl:value-of select="$myparam"/> (Haiti)</xsl:when>
      		<xsl:when test="$myparam.upper='HM'"><xsl:value-of select="$myparam"/> (Heard und die McDonaldinseln)</xsl:when>
      		<xsl:when test="$myparam.upper='HN'"><xsl:value-of select="$myparam"/> (Honduras)</xsl:when>
      		<xsl:when test="$myparam.upper='HK'"><xsl:value-of select="$myparam"/> (Hongkong)</xsl:when>
      		<xsl:when test="$myparam.upper='IN'"><xsl:value-of select="$myparam"/> (Indien)</xsl:when>
      		<xsl:when test="$myparam.upper='ID'"><xsl:value-of select="$myparam"/> (Indonesien)</xsl:when>
      		<xsl:when test="$myparam.upper='IM'"><xsl:value-of select="$myparam"/> (Insel Man)</xsl:when>
      		<xsl:when test="$myparam.upper='IQ'"><xsl:value-of select="$myparam"/> (Irak)</xsl:when>
      		<xsl:when test="$myparam.upper='IE'"><xsl:value-of select="$myparam"/> (Irland)</xsl:when>
      		<xsl:when test="$myparam.upper='IR'"><xsl:value-of select="$myparam"/> (Islamische Republik Iran)</xsl:when>
      		<xsl:when test="$myparam.upper='IS'"><xsl:value-of select="$myparam"/> (Island)</xsl:when>
      		<xsl:when test="$myparam.upper='IL'"><xsl:value-of select="$myparam"/> (Israel)</xsl:when>
      		<xsl:when test="$myparam.upper='IT'"><xsl:value-of select="$myparam"/> (Italien)</xsl:when>
      		<xsl:when test="$myparam.upper='JM'"><xsl:value-of select="$myparam"/> (Jamaika)</xsl:when>
      		<xsl:when test="$myparam.upper='JP'"><xsl:value-of select="$myparam"/> (Japan)</xsl:when>
      		<xsl:when test="$myparam.upper='YE'"><xsl:value-of select="$myparam"/> (Jemen)</xsl:when>
      		<xsl:when test="$myparam.upper='JE'"><xsl:value-of select="$myparam"/> (Jersey)</xsl:when>
      		<xsl:when test="$myparam.upper='JO'"><xsl:value-of select="$myparam"/> (Jordanien)</xsl:when>
      		<xsl:when test="$myparam.upper='KY'"><xsl:value-of select="$myparam"/> (Kaimaninseln)</xsl:when>
      		<xsl:when test="$myparam.upper='KH'"><xsl:value-of select="$myparam"/> (Kambodscha)</xsl:when>
      		<xsl:when test="$myparam.upper='CM'"><xsl:value-of select="$myparam"/> (Kamerun)</xsl:when>
      		<xsl:when test="$myparam.upper='CA'"><xsl:value-of select="$myparam"/> (Kanada)</xsl:when>
      		<xsl:when test="$myparam.upper='KZ'"><xsl:value-of select="$myparam"/> (Kasachstan)</xsl:when>
      		<xsl:when test="$myparam.upper='QA'"><xsl:value-of select="$myparam"/> (Katar)</xsl:when>
      		<xsl:when test="$myparam.upper='KE'"><xsl:value-of select="$myparam"/> (Kenia)</xsl:when>
      		<xsl:when test="$myparam.upper='KG'"><xsl:value-of select="$myparam"/> (Kirgisistan)</xsl:when>
      		<xsl:when test="$myparam.upper='KI'"><xsl:value-of select="$myparam"/> (Kiribati)</xsl:when>
      		<xsl:when test="$myparam.upper='CC'"><xsl:value-of select="$myparam"/> (Kokosinseln (Keeling))</xsl:when>
      		<xsl:when test="$myparam.upper='CO'"><xsl:value-of select="$myparam"/> (Kolumbien)</xsl:when>
      		<xsl:when test="$myparam.upper='KM'"><xsl:value-of select="$myparam"/> (Komoren)</xsl:when>
      		<xsl:when test="$myparam.upper='CG'"><xsl:value-of select="$myparam"/> (Kongo)</xsl:when>
      		<xsl:when test="$myparam.upper='HR'"><xsl:value-of select="$myparam"/> (Kroatien)</xsl:when>
      		<xsl:when test="$myparam.upper='CU'"><xsl:value-of select="$myparam"/> (Kuba)</xsl:when>
      		<xsl:when test="$myparam.upper='KW'"><xsl:value-of select="$myparam"/> (Kuwait)</xsl:when>
      		<xsl:when test="$myparam.upper='LS'"><xsl:value-of select="$myparam"/> (Lesotho)</xsl:when>
      		<xsl:when test="$myparam.upper='LV'"><xsl:value-of select="$myparam"/> (Lettland)</xsl:when>
      		<xsl:when test="$myparam.upper='LB'"><xsl:value-of select="$myparam"/> (Libanon)</xsl:when>
      		<xsl:when test="$myparam.upper='LR'"><xsl:value-of select="$myparam"/> (Liberia)</xsl:when>
      		<xsl:when test="$myparam.upper='LY'"><xsl:value-of select="$myparam"/> (Libyen)</xsl:when>
      		<xsl:when test="$myparam.upper='LI'"><xsl:value-of select="$myparam"/> (Liechtenstein)</xsl:when>
      		<xsl:when test="$myparam.upper='LT'"><xsl:value-of select="$myparam"/> (Litauen)</xsl:when>
      		<xsl:when test="$myparam.upper='LU'"><xsl:value-of select="$myparam"/> (Luxemburg)</xsl:when>
      		<xsl:when test="$myparam.upper='MO'"><xsl:value-of select="$myparam"/> (Macau)</xsl:when>
      		<xsl:when test="$myparam.upper='MG'"><xsl:value-of select="$myparam"/> (Madagaskar)</xsl:when>
      		<xsl:when test="$myparam.upper='MW'"><xsl:value-of select="$myparam"/> (Malawi)</xsl:when>
      		<xsl:when test="$myparam.upper='MY'"><xsl:value-of select="$myparam"/> (Malaysia)</xsl:when>
      		<xsl:when test="$myparam.upper='MV'"><xsl:value-of select="$myparam"/> (Malediven)</xsl:when>
      		<xsl:when test="$myparam.upper='ML'"><xsl:value-of select="$myparam"/> (Mali)</xsl:when>
      		<xsl:when test="$myparam.upper='MT'"><xsl:value-of select="$myparam"/> (Malta)</xsl:when>
      		<xsl:when test="$myparam.upper='MP'"><xsl:value-of select="$myparam"/> (Marianen, Nördliche)</xsl:when>
      		<xsl:when test="$myparam.upper='MA'"><xsl:value-of select="$myparam"/> (Marokko)</xsl:when>
      		<xsl:when test="$myparam.upper='MH'"><xsl:value-of select="$myparam"/> (Marshallinseln)</xsl:when>
      		<xsl:when test="$myparam.upper='MQ'"><xsl:value-of select="$myparam"/> (Martinique)</xsl:when>
      		<xsl:when test="$myparam.upper='MR'"><xsl:value-of select="$myparam"/> (Mauretanien)</xsl:when>
      		<xsl:when test="$myparam.upper='MU'"><xsl:value-of select="$myparam"/> (Mauritius)</xsl:when>
      		<xsl:when test="$myparam.upper='YT'"><xsl:value-of select="$myparam"/> (Mayotte)</xsl:when>
      		<xsl:when test="$myparam.upper='MX'"><xsl:value-of select="$myparam"/> (Mexiko)</xsl:when>
      		<xsl:when test="$myparam.upper='MC'"><xsl:value-of select="$myparam"/> (Monaco)</xsl:when>
      		<xsl:when test="$myparam.upper='MN'"><xsl:value-of select="$myparam"/> (Mongolei)</xsl:when>
      		<xsl:when test="$myparam.upper='MS'"><xsl:value-of select="$myparam"/> (Monserrat)</xsl:when>
      		<xsl:when test="$myparam.upper='ME'"><xsl:value-of select="$myparam"/> (Montenegro)</xsl:when>
      		<xsl:when test="$myparam.upper='MZ'"><xsl:value-of select="$myparam"/> (Mosambik)</xsl:when>
      		<xsl:when test="$myparam.upper='MM'"><xsl:value-of select="$myparam"/> (Myanmar)</xsl:when>
      		<xsl:when test="$myparam.upper='NA'"><xsl:value-of select="$myparam"/> (Namibia)</xsl:when>
      		<xsl:when test="$myparam.upper='NR'"><xsl:value-of select="$myparam"/> (Nauru)</xsl:when>
      		<xsl:when test="$myparam.upper='NP'"><xsl:value-of select="$myparam"/> (Nepal)</xsl:when>
      		<xsl:when test="$myparam.upper='NC'"><xsl:value-of select="$myparam"/> (Neukaledonien)</xsl:when>
      		<xsl:when test="$myparam.upper='NZ'"><xsl:value-of select="$myparam"/> (Neuseeland)</xsl:when>
      		<xsl:when test="$myparam.upper='NI'"><xsl:value-of select="$myparam"/> (Nicaragua)</xsl:when>
      		<xsl:when test="$myparam.upper='NL'"><xsl:value-of select="$myparam"/> (Niederlande)</xsl:when>
      		<xsl:when test="$myparam.upper='NE'"><xsl:value-of select="$myparam"/> (Niger)</xsl:when>
      		<xsl:when test="$myparam.upper='NG'"><xsl:value-of select="$myparam"/> (Nigeria)</xsl:when>
      		<xsl:when test="$myparam.upper='NU'"><xsl:value-of select="$myparam"/> (Niue)</xsl:when>
      		<xsl:when test="$myparam.upper='NF'"><xsl:value-of select="$myparam"/> (Norfolkinsel)</xsl:when>
      		<xsl:when test="$myparam.upper='NO'"><xsl:value-of select="$myparam"/> (Norwegen)</xsl:when>
      		<xsl:when test="$myparam.upper='OM'"><xsl:value-of select="$myparam"/> (Oman)</xsl:when>
      		<xsl:when test="$myparam.upper='AT'"><xsl:value-of select="$myparam"/> (Österreich)</xsl:when>
      		<xsl:when test="$myparam.upper='PK'"><xsl:value-of select="$myparam"/> (Pakistan)</xsl:when>
      		<xsl:when test="$myparam.upper='PW'"><xsl:value-of select="$myparam"/> (Palau)</xsl:when>
      		<xsl:when test="$myparam.upper='PS'"><xsl:value-of select="$myparam"/> (Palestine, State of)</xsl:when>
      		<xsl:when test="$myparam.upper='PA'"><xsl:value-of select="$myparam"/> (Panama)</xsl:when>
      		<xsl:when test="$myparam.upper='PG'"><xsl:value-of select="$myparam"/> (Papua-Neuguinea)</xsl:when>
      		<xsl:when test="$myparam.upper='PY'"><xsl:value-of select="$myparam"/> (Paraguay)</xsl:when>
      		<xsl:when test="$myparam.upper='PE'"><xsl:value-of select="$myparam"/> (Peru)</xsl:when>
      		<xsl:when test="$myparam.upper='PH'"><xsl:value-of select="$myparam"/> (Philippinen)</xsl:when>
      		<xsl:when test="$myparam.upper='PN'"><xsl:value-of select="$myparam"/> (Pitcairninseln)</xsl:when>
      		<xsl:when test="$myparam.upper='BO'"><xsl:value-of select="$myparam"/> (Plurinationaler Staat Bolivien)</xsl:when>
      		<xsl:when test="$myparam.upper='PL'"><xsl:value-of select="$myparam"/> (Polen)</xsl:when>
      		<xsl:when test="$myparam.upper='PT'"><xsl:value-of select="$myparam"/> (Portugal)</xsl:when>
      		<xsl:when test="$myparam.upper='PR'"><xsl:value-of select="$myparam"/> (Puerto Rico)</xsl:when>
      		<xsl:when test="$myparam.upper='KR'"><xsl:value-of select="$myparam"/> (Republik Korea)</xsl:when>
      		<xsl:when test="$myparam.upper='MD'"><xsl:value-of select="$myparam"/> (Republik Moldau)</xsl:when>
      		<xsl:when test="$myparam.upper='RE'"><xsl:value-of select="$myparam"/> (Réunion)</xsl:when>
      		<xsl:when test="$myparam.upper='RW'"><xsl:value-of select="$myparam"/> (Ruanda)</xsl:when>
      		<xsl:when test="$myparam.upper='RO'"><xsl:value-of select="$myparam"/> (Rumänien)</xsl:when>
      		<xsl:when test="$myparam.upper='RU'"><xsl:value-of select="$myparam"/> (Russische Föderation)</xsl:when>
      		<xsl:when test="$myparam.upper='SB'"><xsl:value-of select="$myparam"/> (Salomonen)</xsl:when>
      		<xsl:when test="$myparam.upper='ZM'"><xsl:value-of select="$myparam"/> (Sambia)</xsl:when>
      		<xsl:when test="$myparam.upper='WS'"><xsl:value-of select="$myparam"/> (Samoa)</xsl:when>
      		<xsl:when test="$myparam.upper='SM'"><xsl:value-of select="$myparam"/> (San Marino)</xsl:when>
      		<xsl:when test="$myparam.upper='ST'"><xsl:value-of select="$myparam"/> (São Tomé und Príncipe)</xsl:when>
      		<xsl:when test="$myparam.upper='SA'"><xsl:value-of select="$myparam"/> (Saudi-Arabien)</xsl:when>
      		<xsl:when test="$myparam.upper='SE'"><xsl:value-of select="$myparam"/> (Schweden)</xsl:when>
      		<xsl:when test="$myparam.upper='CH'"><xsl:value-of select="$myparam"/> (Schweiz)</xsl:when>
      		<xsl:when test="$myparam.upper='SN'"><xsl:value-of select="$myparam"/> (Senegal)</xsl:when>
      		<xsl:when test="$myparam.upper='RS'"><xsl:value-of select="$myparam"/> (Serbien)</xsl:when>
      		<xsl:when test="$myparam.upper='SC'"><xsl:value-of select="$myparam"/> (Seychellen)</xsl:when>
      		<xsl:when test="$myparam.upper='SL'"><xsl:value-of select="$myparam"/> (Sierra Leone)</xsl:when>
      		<xsl:when test="$myparam.upper='ZW'"><xsl:value-of select="$myparam"/> (Simbabwe)</xsl:when>
      		<xsl:when test="$myparam.upper='SG'"><xsl:value-of select="$myparam"/> (Singapur)</xsl:when>
      		<xsl:when test="$myparam.upper='SK'"><xsl:value-of select="$myparam"/> (Slowakei)</xsl:when>
      		<xsl:when test="$myparam.upper='SI'"><xsl:value-of select="$myparam"/> (Slowenien)</xsl:when>
      		<xsl:when test="$myparam.upper='SO'"><xsl:value-of select="$myparam"/> (Somalia)</xsl:when>
      		<xsl:when test="$myparam.upper='ES'"><xsl:value-of select="$myparam"/> (Spanien)</xsl:when>
      		<xsl:when test="$myparam.upper='LK'"><xsl:value-of select="$myparam"/> (Sri Lanka)</xsl:when>
      		<xsl:when test="$myparam.upper='BL'"><xsl:value-of select="$myparam"/> (St. Barthélemy)</xsl:when>
      		<xsl:when test="$myparam.upper='SH'"><xsl:value-of select="$myparam"/> (St. Helena, Ascension und Tristan da Cunha)</xsl:when>
      		<xsl:when test="$myparam.upper='KN'"><xsl:value-of select="$myparam"/> (St. Kitts und Nevis)</xsl:when>
      		<xsl:when test="$myparam.upper='LC'"><xsl:value-of select="$myparam"/> (St. Lucia)</xsl:when>
      		<xsl:when test="$myparam.upper='MF'"><xsl:value-of select="$myparam"/> (St. Martin (französischer Teil))</xsl:when>
      		<xsl:when test="$myparam.upper='SX'"><xsl:value-of select="$myparam"/> (St. Martin (Niederländischer Teil))</xsl:when>
      		<xsl:when test="$myparam.upper='PM'"><xsl:value-of select="$myparam"/> (St. Pierre und Miquelon)</xsl:when>
      		<xsl:when test="$myparam.upper='VC'"><xsl:value-of select="$myparam"/> (St. Vincent und die Grenadinen)</xsl:when>
      		<xsl:when test="$myparam.upper='ZA'"><xsl:value-of select="$myparam"/> (Südafrika)</xsl:when>
      		<xsl:when test="$myparam.upper='SD'"><xsl:value-of select="$myparam"/> (Sudan)</xsl:when>
      		<xsl:when test="$myparam.upper='GS'"><xsl:value-of select="$myparam"/> (Südgeorgien und die Südlichen Sandwichinseln)</xsl:when>
      		<xsl:when test="$myparam.upper='SS'"><xsl:value-of select="$myparam"/> (Südsudan)</xsl:when>
      		<xsl:when test="$myparam.upper='SR'"><xsl:value-of select="$myparam"/> (Suriname)</xsl:when>
      		<xsl:when test="$myparam.upper='SJ'"><xsl:value-of select="$myparam"/> (Svalbard und Jan Mayen)</xsl:when>
      		<xsl:when test="$myparam.upper='SZ'"><xsl:value-of select="$myparam"/> (Eswatini)</xsl:when>
      		<xsl:when test="$myparam.upper='TJ'"><xsl:value-of select="$myparam"/> (Tadschikistan)</xsl:when>
      		<xsl:when test="$myparam.upper='TW'"><xsl:value-of select="$myparam"/> (Taiwan)</xsl:when>
      		<xsl:when test="$myparam.upper='TH'"><xsl:value-of select="$myparam"/> (Thailand)</xsl:when>
      		<xsl:when test="$myparam.upper='TL'"><xsl:value-of select="$myparam"/> (Timor-Leste)</xsl:when>
      		<xsl:when test="$myparam.upper='TG'"><xsl:value-of select="$myparam"/> (Togo)</xsl:when>
      		<xsl:when test="$myparam.upper='TK'"><xsl:value-of select="$myparam"/> (Tokelau)</xsl:when>
      		<xsl:when test="$myparam.upper='TO'"><xsl:value-of select="$myparam"/> (Tonga)</xsl:when>
      		<xsl:when test="$myparam.upper='TT'"><xsl:value-of select="$myparam"/> (Trinidad und Tobago)</xsl:when>
      		<xsl:when test="$myparam.upper='TD'"><xsl:value-of select="$myparam"/> (Tschad)</xsl:when>
      		<xsl:when test="$myparam.upper='CZ'"><xsl:value-of select="$myparam"/> (Tschechien)</xsl:when>
      		<xsl:when test="$myparam.upper='TN'"><xsl:value-of select="$myparam"/> (Tunesien)</xsl:when>
      		<xsl:when test="$myparam.upper='TR'"><xsl:value-of select="$myparam"/> (Türkei)</xsl:when>
      		<xsl:when test="$myparam.upper='TM'"><xsl:value-of select="$myparam"/> (Turkmenistan)</xsl:when>
      		<xsl:when test="$myparam.upper='TC'"><xsl:value-of select="$myparam"/> (Turks- und Caicosinseln)</xsl:when>
      		<xsl:when test="$myparam.upper='TV'"><xsl:value-of select="$myparam"/> (Tuvalu)</xsl:when>
      		<xsl:when test="$myparam.upper='UG'"><xsl:value-of select="$myparam"/> (Uganda)</xsl:when>
      		<xsl:when test="$myparam.upper='UA'"><xsl:value-of select="$myparam"/> (Ukraine)</xsl:when>
      		<xsl:when test="$myparam.upper='HU'"><xsl:value-of select="$myparam"/> (Ungarn)</xsl:when>
      		<xsl:when test="$myparam.upper='UY'"><xsl:value-of select="$myparam"/> (Uruguay)</xsl:when>
      		<xsl:when test="$myparam.upper='UZ'"><xsl:value-of select="$myparam"/> (Usbekistan)</xsl:when>
      		<xsl:when test="$myparam.upper='VU'"><xsl:value-of select="$myparam"/> (Vanuatu)</xsl:when>
      		<xsl:when test="$myparam.upper='VA'"><xsl:value-of select="$myparam"/> (Vatikanstadt)</xsl:when>
      		<xsl:when test="$myparam.upper='AE'"><xsl:value-of select="$myparam"/> (Vereinigte Arabische Emirate)</xsl:when>
      		<xsl:when test="$myparam.upper='TZ'"><xsl:value-of select="$myparam"/> (Vereinigte Republik Tansania)</xsl:when>
      		<xsl:when test="$myparam.upper='US'"><xsl:value-of select="$myparam"/> (Vereinigte Staaten)</xsl:when>
      		<xsl:when test="$myparam.upper='GB'"><xsl:value-of select="$myparam"/> (Vereinigtes Königreich)</xsl:when>
      		<xsl:when test="$myparam.upper='VN'"><xsl:value-of select="$myparam"/> (Vietnam)</xsl:when>
      		<xsl:when test="$myparam.upper='WF'"><xsl:value-of select="$myparam"/> (Wallis und Futuna)</xsl:when>
      		<xsl:when test="$myparam.upper='CX'"><xsl:value-of select="$myparam"/> (Weihnachtsinsel)</xsl:when>
      		<xsl:when test="$myparam.upper='BY'"><xsl:value-of select="$myparam"/> (Weißrussland)</xsl:when>
      		<xsl:when test="$myparam.upper='EH'"><xsl:value-of select="$myparam"/> (Westsahara)</xsl:when>
      		<xsl:when test="$myparam.upper='CF'"><xsl:value-of select="$myparam"/> (Zentralafrikanische Republik)</xsl:when>
      		<xsl:when test="$myparam.upper='CY'"><xsl:value-of select="$myparam"/> (Zypern)</xsl:when>
   			<xsl:otherwise><xsl:value-of select="$myparam"/></xsl:otherwise>
		</xsl:choose>
	</xsl:template>

</xsl:stylesheet>