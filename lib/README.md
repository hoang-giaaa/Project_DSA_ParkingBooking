# MySQL JDBC driver

Place `mysql-connector-j-8.4.0.jar` in this directory, or pass its actual path:

```powershell
.\start.cmd -ConnectorJar 'C:\path\to\mysql-connector-j-8.4.0.jar'
```

Obtain Connector/J from Oracle/MySQL. JAR files are installed locally and ignored
by Git. `-Test`, `-Demo`, `-BuildOnly` and `-Benchmark` do not require this driver.
