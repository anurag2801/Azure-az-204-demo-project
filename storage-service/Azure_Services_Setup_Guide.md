# Azure Services Setup Guide for Storage Service

This guide provides step-by-step instructions for creating and configuring the Azure services required by the `storage-service`: **Azure Blob Storage** and **Azure SQL Database**.

---

## 1. Azure Blob Storage Setup

Azure Blob Storage is Microsoft's object storage solution for the cloud, perfect for storing text or binary data like documents, images, and videos.

### Step 1: Create a Storage Account
1. Log in to the [Azure Portal](https://portal.azure.com/).
2. In the search bar at the top, type **Storage accounts** and select it from the services list.
3. Click the **+ Create** button.
4. **Basics Tab:**
   - **Subscription:** Select your AZ-204 learning subscription.
   - **Resource Group:** Select your existing resource group (e.g., the one you used for other services) or click **Create new** (e.g., `rg-fin-project`).
   - **Storage account name:** Enter a globally unique name (lowercase letters and numbers only, e.g., `finstorage<yourname>`). *Note this down.*
   - **Region:** Choose a region close to you (e.g., `East US`, `West Europe`).
   - **Primary service:** Select `Azure Blob Storage or Azure Data Lake Storage Gen 2`.
   - **Performance:** `Standard` is fine for learning.
   - **Redundancy:** `Locally-redundant storage (LRS)` is the cheapest option and perfect for development/testing.
5. Click **Review + create** at the bottom, wait for validation to pass, and then click **Create**.
6. Wait for the deployment to complete, then click **Go to resource**.

### Step 2: Create a Blob Container
A container groups a set of blobs, similar to a folder in a file system.
1. On your Storage Account page, look at the left-hand menu. Under the **Data storage** section, click on **Containers**.
2. Click the **+ Container** button.
3. **Name:** Enter a name for your container (e.g., `fin-documents` or `mycontainer`). *Note this down.*
4. **Public access level:** Leave it as `Private (no anonymous access)` for security.
5. Click **Create**.

### Step 3: Get Credentials for Spring Boot
Your Spring Boot application needs credentials to talk to this storage account.
1. On your Storage Account page, look at the left-hand menu. Under the **Security + networking** section, click on **Access keys**.
2. **Important:** Never share these keys publicly (like on GitHub). 
3. You will see `key1` and `key2`. Under `key1`, click the **Show** button next to **Key**.
4. Copy the **Key** value. *Note this down.*
5. The **Endpoint** will be `https://<your-storage-account-name>.blob.core.windows.net`.

**Information you need for `application.yml`:**
*   `endpoint`: `https://<your-storage-account-name>.blob.core.windows.net`
*   `account-name`: `<your-storage-account-name>`
*   `account-key`: `<your-copied-key1-value>`
*   `container-name`: `<your-container-name>`

---

## 2. Azure SQL Database Setup

Azure SQL Database is a fully managed platform as a service (PaaS) database engine that handles most of the database management functions.

### Step 1: Create an SQL Database
1. In the Azure Portal search bar, type **SQL databases** and select it.
2. Click **+ Create**.
3. **Basics Tab:**
   - **Subscription:** Select your subscription.
   - **Resource Group:** Select the same resource group as your storage account.
   - **Database name:** Enter a name (e.g., `fin-sql-db`). *Note this down.*
   - **Server:** Click **Create new**.
     - **Server name:** Enter a globally unique name (e.g., `fin-sql-server-<yourname>`). *Note this down.*
     - **Location:** Choose the same region as your storage account.
     - **Authentication method:** Select **Use SQL authentication** (simplest for starting out).
     - **Server admin login:** Enter a username (e.g., `sqladmin`). *Note this down.*
     - **Password:** Enter a strong password and confirm it. *Note this down.*
     - Click **OK** to create the server.
   - **Want to use SQL elastic pool?** No.
   - **Compute + storage:** Click **Configure database**.
     - For learning and cost-saving, change the tier from `General Purpose` to **`Basic`** (or `Standard` with the lowest DTUs). Basic costs about $5/month. Click **Apply**.
4. **Networking Tab:**
   - **Connectivity method:** Select `Public endpoint`.
   - **Allow Azure services and resources to access this server:** Set to **Yes**. (Crucial for Azure Spring Apps or Azure Container Apps to connect without complex VNet setup).
   - **Add current client IP address:** Set to **Yes**. (Crucial so you can connect from your local laptop for testing/development).
5. Click **Review + create**, wait for validation, then click **Create**.
6. Wait for deployment to finish (this can take a few minutes), then click **Go to resource**.

### Step 2: Get the Connection String
1. On your SQL Database page, look at the left menu. Under **Settings**, click on **Connection strings**.
2. Make sure the **JDBC** tab is selected (since we are using Java/Spring Boot).
3. Copy the entire connection string provided. It will look something like this:
   `jdbc:sqlserver://<your-server-name>.database.windows.net:1433;database=<your-db-name>;user=<your-admin-user>@<your-server-name>;password={your_password_here};encrypt=true;trustServerCertificate=false;hostNameInCertificate=*.database.windows.net;loginTimeout=30;`

**Information you need for `application.yml`:**
*   `url`: The JDBC string copied above (replace `{your_password_here}` with your actual password if you are hardcoding it, though using the `spring.datasource.password` property is cleaner).
*   `username`: `<your-admin-user>@<your-server-name>` (or just `<your-admin-user>`)
*   `password`: `<your-password>`

---

## 3. How to Update Your Spring Boot Config

Once you have gathered all the information above, you will update your `storage-service/src/main/resources/application.yml` file. 

Instead of hardcoding passwords directly in the file (which is bad practice), we use environment variables. In Azure Spring Apps, you will set these environment variables in the portal. For local development, you can set them in your IDE (IntelliJ/Eclipse/VS Code) run configuration.

Example `application.yml`:

```yaml
spring:
  cloud:
    azure:
      storage:
        blob:
          endpoint: ${AZURE_STORAGE_ENDPOINT}
          account-name: ${AZURE_STORAGE_ACCOUNT_NAME}
          account-key: ${AZURE_STORAGE_ACCOUNT_KEY}
  datasource:
    url: ${AZURE_SQL_URL}
    username: ${AZURE_SQL_USER}
    password: ${AZURE_SQL_PASSWORD}

azure:
  storage:
    container-name: ${BLOB_CONTAINER_NAME}
```

If you prefer to hardcode them just to get it working locally first, you can replace the `${...}` parts with your actual copied values.