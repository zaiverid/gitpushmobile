package com.gitpushmobile.network;

import com.gitpushmobile.model.Branch;
import com.gitpushmobile.model.Commit;
import com.gitpushmobile.model.FileContent;
import com.gitpushmobile.model.PushRequest;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.model.User;

import java.util.List;
import java.util.Map;

import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface GitHubApiService {

    @GET("user")
    Call<User> getAuthenticatedUser();

    @GET("user/repos")
    Call<List<Repository>> getUserRepositories(
            @Query("sort") String sort,
            @Query("direction") String direction,
            @Query("per_page") int perPage,
            @Query("page") int page,
            @Query("affiliation") String affiliation
    );

    @GET("repos/{owner}/{repo}/branches")
    Call<List<Branch>> getBranches(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("per_page") int perPage
    );

    @GET("repos/{owner}/{repo}/contents/{path}")
    Call<List<FileContent>> getDirectoryContents(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path(value = "path", encoded = true) String path,
            @Query("ref") String ref
    );

    @GET("repos/{owner}/{repo}/contents/{path}")
    Call<FileContent> getFileMetadata(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path(value = "path", encoded = true) String path,
            @Query("ref") String ref
    );

    @GET("repos/{owner}/{repo}/readme")
    Call<FileContent> getReadme(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("ref") String ref
    );

    @GET("repos/{owner}/{repo}/languages")
    Call<Map<String, Long>> getRepositoryLanguages(
            @Path("owner") String owner,
            @Path("repo") String repo
    );

    @PUT("repos/{owner}/{repo}/contents/{path}")
    Call<FileContent.PutContentResponse> putFileContent(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path(value = "path", encoded = true) String path,
            @Body FileContent.PutContentRequest body
    );

    @GET("repos/{owner}/{repo}/commits")
    Call<List<Commit>> getCommits(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("sha") String branch,
            @Query("author") String author,
            @Query("per_page") int perPage,
            @Query("page") int page
    );

    @GET("repos/{owner}/{repo}/commits/{sha}")
    Call<Commit> getCommitDetail(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("sha") String sha
    );

    // Git Data API endpoints for chunked >1MB uploads
    @POST("repos/{owner}/{repo}/git/blobs")
    Call<PushRequest.GitBlobResponse> createBlob(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Body RequestBody chunkedBody
    );

    @GET("repos/{owner}/{repo}/git/ref/heads/{branch}")
    Call<PushRequest.GitRefResponse> getBranchRef(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path(value = "branch", encoded = true) String branch
    );

    @GET("repos/{owner}/{repo}/git/commits/{sha}")
    Call<PushRequest.GitCommitResponse> getGitCommit(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path("sha") String sha
    );

    @POST("repos/{owner}/{repo}/git/trees")
    Call<PushRequest.GitTreeResponse> createTree(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Body PushRequest.GitTreeRequest treeRequest
    );

    @POST("repos/{owner}/{repo}/git/commits")
    Call<PushRequest.GitCommitResponse> createGitCommit(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Body PushRequest.GitCommitRequest commitRequest
    );

    @PATCH("repos/{owner}/{repo}/git/refs/heads/{branch}")
    Call<PushRequest.GitRefResponse> updateBranchRef(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Path(value = "branch", encoded = true) String branch,
            @Body PushRequest.GitRefUpdateRequest refUpdateRequest
    );
}
