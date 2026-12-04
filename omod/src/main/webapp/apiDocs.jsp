<%@ include file="/WEB-INF/template/include.jsp"%>
<openmrs:require privilege="Manage RESTWS" otherwise="/login.htm" redirect="/module/webservices/rest/settings.form" />
<%@ include file="/WEB-INF/template/header.jsp"%>

<%-- See swagger-ui-dist/swagger-initializer.js on how to load swagger ui --%>

<link rel="stylesheet" type="text/css" href="<openmrs:contextPath/>/moduleResources/webservices/rest/js/swagger-ui-5.36.0/swagger-ui.css" >
<link rel="icon" type="image/png" href="<openmrs:contextPath/>/moduleResources/webservices/rest/js/swagger-ui-5.36.0/favicon-32x32.png" sizes="32x32" />
<link rel="icon" type="image/png" href="<openmrs:contextPath/>/moduleResources/webservices/rest/js/swagger-ui-5.36.0/favicon-16x16.png" sizes="16x16" />


<style>
  html
  {
    box-sizing: border-box;
    overflow: -moz-scrollbars-vertical;
    overflow-y: scroll;
  }
  *,
  *:before,
  *:after
  {
    box-sizing: inherit;
  }

  body {
    margin:0;
    background: #fafafa;
  }

  .error {
    background-color: transparent;
  }
</style>

<div id="swagger-ui"></div>

<script src="${pageContext.request.contextPath}/moduleResources/webservices/rest/js/swagger-ui-5.36.0/swagger-ui-bundle.js" charset="UTF-8"> </script>
  <script type="text/javascript">
      window.onload = function() {
          // Only the module's own spec may be loaded: queryConfigEnabled stops ?url= and ?config= from
          // overriding it, and BaseLayout leaves out the top bar's free-text URL box.
          const ui = SwaggerUIBundle({
              url: "${pageContext.request.contextPath}/module/webservices/rest/swagger.json",
              queryConfigEnabled: false,
              validatorUrl: null,
              dom_id: '#swagger-ui',
              presets: [
                  SwaggerUIBundle.presets.apis
              ],
              layout: "BaseLayout",
              tagsSorter: 'alpha'
          });

          window.ui = ui
      };
</script>

<%@ include file="/WEB-INF/template/footer.jsp"%>
